package mx.unam.fca.scvi.compras.aplicacion;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import mx.unam.fca.scvi.compras.infraestructura.CuentaPorPagarDao;
import mx.unam.fca.scvi.compras.dominio.Compra;
import mx.unam.fca.scvi.compras.dominio.CuentaPorPagar;
import mx.unam.fca.scvi.compras.dominio.EstadoCuentaPorPagar;
import mx.unam.fca.scvi.compras.dominio.Proveedor;
import mx.unam.fca.scvi.ventas.common.Dinero;
import mx.unam.fca.scvi.ventas.common.Reglas;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cuentas por pagar: generación por parcialidades, intereses, cancelación y consultas (COM-25 a COM-30).
 * La fórmula del interés está pendiente de definir con la stakeholder (ver calcularInteres).
 *
 * Subsistema: Compras.
 *
 * @author Álvarez Aguilar Saúl Antonio Equipo 2
 * @author Pérez Flores Roberto Carlos Equipo 2
 * @author Pérez Muñoz Diego Equipo 2
 *
 * Fecha creación: 29-11-2026
 *
 * Fecha modificación: 15-12-2026
 *
 * Contacto en caso de fallos: Diego_prmz
 */
@Service
@Transactional
public class CuentaPorPagarService {

    /** Cuenta con los datos que se muestran en las consultas. */
    public record Renglon(CuentaPorPagar cuenta, String proveedor, boolean vencida, boolean generaIntereses) {
    }

    /** Cuentas encontradas y el total pendiente. */
    public record Consulta(List<Renglon> cuentas, BigDecimal totalPendiente) {
    }

    private final CuentaPorPagarDao cuentaDao;
    private final ProveedorService proveedorService;

    public CuentaPorPagarService(CuentaPorPagarDao cuentaDao, ProveedorService proveedorService) {
        this.cuentaDao = cuentaDao;
        this.proveedorService = proveedorService;
    }

    /**
     * COM-25: N parcialidades según el proveedor (1 si no da crédito). La parcialidad i vence a los
     * i x díasCredito de la compra y la última absorbe los centavos para que la suma sea exacta.
     */
    public List<CuentaPorPagar> generar(Compra compra, Proveedor proveedor) {
        int n = proveedor.getDiasCredito() == 0 ? 1 : proveedor.getNumeroParcialidades();
        BigDecimal base = compra.getTotal().divide(BigDecimal.valueOf(n), 2, RoundingMode.DOWN);
        Reglas.exigir(base.signum() > 0, "El total es demasiado pequeño para dividirlo en " + n + " parcialidades");
        List<CuentaPorPagar> cuentas = new ArrayList<>();
        for (int i = 1; i <= n; i++) {
            BigDecimal monto = i < n ? base
                    : compra.getTotal().subtract(base.multiply(BigDecimal.valueOf(n - 1L)));
            cuentas.add(cuentaDao.insertarCuenta(new CuentaPorPagar(null, compra.getProveedorId(),
                    compra.getCompraId(), i, n, compra.getFechaCompra(),
                    compra.getFechaCompra().plusDays((long) proveedor.getDiasCredito() * i), monto, BigDecimal.ZERO,
                    BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, EstadoCuentaPorPagar.PENDIENTE, false,
                    null, null, null)));
        }
        return cuentas;
    }

    /**
     * COM-26: cada cuenta vencida genera interés una sola vez y se acumula en la siguiente cuenta abierta del
     * proveedor; si no hay otra, en ella misma.
     */
    public void actualizarIntereses(LocalDate hoy) {
        List<CuentaPorPagar> abiertas = cuentaDao.pendientes(null, null, null);
        for (int i = 0; i < abiertas.size(); i++) {
            CuentaPorPagar vencida = abiertas.get(i);
            if (vencida.isInteresGenerado() || !vencida.vencida(hoy)) {
                continue;
            }
            Proveedor proveedor = proveedorService.obtener(vencida.getProveedorId());
            if (!proveedor.isCobraIntereses()) {
                continue;
            }
            // Se bloquea y relee antes de escribir para no pisar un pago que ocurra al mismo tiempo.
            cuentaDao.buscarParaActualizar(vencida.getCuentaPorPagarId());
            if (vencida.isInteresGenerado() || !vencida.vencida(hoy)) {
                continue;
            }
            BigDecimal interes = calcularInteres(vencida, proveedor);
            if (interes.signum() == 0) {
                continue;
            }
            CuentaPorPagar destino = abiertas.subList(i + 1, abiertas.size()).stream()
                    .filter(c -> c.getProveedorId().equals(vencida.getProveedorId()))
                    .findFirst().orElse(vencida);
            cuentaDao.buscarParaActualizar(destino.getCuentaPorPagarId());
            destino = destino.admitePagos() ? destino : vencida;
            destino.setInteresAcumulado(destino.getInteresAcumulado().add(interes));
            vencida.setInteresGenerado(true);
            cuentaDao.guardarCambios();
        }
    }

    /** Propuesta provisional: tasa del proveedor aplicada una vez sobre el capital pendiente. */
    private BigDecimal calcularInteres(CuentaPorPagar cuenta, Proveedor proveedor) {
        return Dinero.porcentaje(capitalPendiente(cuenta), proveedor.getTasa()).max(BigDecimal.ZERO);
    }

    /** Parte del monto original que todavía no se paga ni se cancela. */
    public BigDecimal capitalPendiente(CuentaPorPagar cuenta) {
        return cuenta.getSaldo().subtract(cuenta.getInteresPendiente());
    }

    /** COM-27. */
    public CuentaPorPagar obtener(long cuentaPorPagarId) {
        actualizarIntereses(LocalDate.now());
        return buscar(cuentaPorPagarId);
    }

    /** COM-28: guarda fecha, hora, usuario y motivo; se cancela solo el saldo y los pagos se conservan. */
    public CuentaPorPagar cancelar(long cuentaPorPagarId, Long usuarioId, String motivo) {
        CuentaPorPagar cuenta = Reglas.encontrado(cuentaDao.buscarParaActualizar(cuentaPorPagarId),
                "Cuenta por pagar " + cuentaPorPagarId + " no encontrada");
        Reglas.exigir(cuenta.admitePagos(), "La cuenta no se puede cancelar (estado " + cuenta.getEstado() + ")");
        Reglas.exigir(usuarioId != null, "El usuario que cancela es obligatorio");
        String limpio = Reglas.texto(motivo, "motivo");
        Reglas.exigir(limpio.length() <= 200, "El motivo admite máximo 200 caracteres");
        marcarCancelada(cuenta, usuarioId, limpio);
        cuentaDao.guardarCambios();
        return cuenta;
    }

    /**
     * COM-19: cancela el saldo de las cuentas abiertas de la compra.
     *
     * @return lo que ya se había pagado de esa compra y queda por recuperar con el proveedor
     */
    public BigDecimal cancelarPorCompra(long compraId, long usuarioId, String motivo) {
        BigDecimal pagado = BigDecimal.ZERO;
        for (CuentaPorPagar cuenta : cuentaDao.porCompra(compraId)) {
            cuentaDao.buscarParaActualizar(cuenta.getCuentaPorPagarId());
            pagado = pagado.add(cuenta.getMontoPagado());
            if (cuenta.admitePagos()) {
                marcarCancelada(cuenta, usuarioId, motivo);
            }
        }
        cuentaDao.guardarCambios();
        return pagado;
    }

    /**
     * COM-20: descuenta el importe devuelto del capital pendiente, empezando por la última parcialidad.
     *
     * @return lo que no se pudo descontar porque ya estaba pagado (saldo a favor)
     */
    public BigDecimal aplicarDevolucion(long compraId, BigDecimal importe, long usuarioId, String motivo) {
        BigDecimal restante = importe;
        List<CuentaPorPagar> cuentas = new ArrayList<>(cuentaDao.porCompra(compraId));
        cuentas.sort(Comparator.comparingInt(CuentaPorPagar::getNumeroParcialidad).reversed());
        for (CuentaPorPagar cuenta : cuentas) {
            cuentaDao.buscarParaActualizar(cuenta.getCuentaPorPagarId());
            if (restante.signum() == 0 || !cuenta.admitePagos()) {
                continue;
            }
            BigDecimal descuento = restante.min(capitalPendiente(cuenta)).max(BigDecimal.ZERO);
            cuenta.setMontoCancelado(cuenta.getMontoCancelado().add(descuento));
            restante = restante.subtract(descuento);
            if (cuenta.getSaldo().signum() == 0) {
                if (cuenta.getMontoPagado().signum() == 0) {
                    cuenta.setEstado(EstadoCuentaPorPagar.CANCELADA);
                    cuenta.setFechaCancelacion(LocalDateTime.now());
                    cuenta.setUsuarioCancelacionId(usuarioId);
                    cuenta.setMotivoCancelacion(motivo);
                } else {
                    cuenta.setEstado(EstadoCuentaPorPagar.PAGADA);
                }
            }
        }
        cuentaDao.guardarCambios();
        return restante;
    }

    /**
     * Consulta única de cuentas pendientes (COM-29 por periodo, COM-30 por proveedor y periodo, y la lista que
     * se muestra antes de pagar en COM-31). El periodo se aplica a la fecha límite; las que tienen interés van primero.
     */
    public Consulta pendientes(Long proveedorId, String nombre, LocalDate desde, LocalDate hasta) {
        if (desde != null || hasta != null) {
            Reglas.periodo(desde, hasta);
        }
        Long id = proveedorService.resolverId(proveedorId, nombre);
        LocalDate hoy = LocalDate.now();
        actualizarIntereses(hoy);
        List<Renglon> renglones = cuentaDao.pendientes(id, desde, hasta).stream()
                .sorted(Comparator.comparing(CuentaPorPagar::isPrioritaria).reversed()
                        .thenComparing(CuentaPorPagar::getFechaLimite)
                        .thenComparing(CuentaPorPagar::getCuentaPorPagarId))
                .map(c -> renglon(c, hoy))
                .toList();
        Reglas.conDatos(renglones);
        return new Consulta(renglones, renglones.stream().map(r -> r.cuenta().getSaldo())
                .reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    private Renglon renglon(CuentaPorPagar cuenta, LocalDate hoy) {
        Proveedor proveedor = proveedorService.obtener(cuenta.getProveedorId());
        boolean vencida = cuenta.vencida(hoy);
        return new Renglon(cuenta, proveedor.getNombre(), vencida,
                cuenta.getInteresPendiente().signum() > 0 || (vencida && proveedor.isCobraIntereses()));
    }

    private CuentaPorPagar buscar(long cuentaPorPagarId) {
        return Reglas.encontrado(cuentaDao.buscarPorId(cuentaPorPagarId),
                "Cuenta por pagar " + cuentaPorPagarId + " no encontrada");
    }

    private void marcarCancelada(CuentaPorPagar cuenta, long usuarioId, String motivo) {
        cuenta.setMontoCancelado(cuenta.getMontoCancelado().add(cuenta.getSaldo()));
        cuenta.setEstado(EstadoCuentaPorPagar.CANCELADA);
        cuenta.setFechaCancelacion(LocalDateTime.now());
        cuenta.setUsuarioCancelacionId(usuarioId);
        cuenta.setMotivoCancelacion(motivo);
    }
}
