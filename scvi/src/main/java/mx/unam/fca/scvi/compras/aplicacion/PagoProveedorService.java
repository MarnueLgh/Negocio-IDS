package mx.unam.fca.scvi.compras.aplicacion;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import mx.unam.fca.scvi.compras.infraestructura.CuentaPorPagarDao;
import mx.unam.fca.scvi.compras.infraestructura.PagoProveedorDao;
import mx.unam.fca.scvi.compras.dominio.CuentaPorPagar;
import mx.unam.fca.scvi.compras.dominio.DetallePagoProveedor;
import mx.unam.fca.scvi.compras.dominio.EstadoCuentaPorPagar;
import mx.unam.fca.scvi.compras.dominio.PagoProveedor;
import mx.unam.fca.scvi.ventas.common.Dinero;
import mx.unam.fca.scvi.ventas.common.Reglas;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Pagos a proveedores (COM-31 a COM-33). No genera contabilidad: solo deja disponible la información.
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
public class PagoProveedorService {

    /** Datos de un pago que puede cubrir varias cuentas del proveedor. */
    public record Solicitud(Long proveedorId, Long usuarioId, List<Aplicacion> cuentas) {
        /** Cuánto del pago se aplica a una cuenta (total o parcial). */
        public record Aplicacion(Long cuentaPorPagarId, BigDecimal monto) {
        }
    }

    /** Pago registrado y su aplicación por cuenta. */
    public record Resultado(PagoProveedor pago, String proveedor, List<DetallePagoProveedor> cuentas) {
    }

    /** Pagos encontrados y su suma. */
    public record Consulta(List<PagoProveedor> pagos, BigDecimal total) {
    }

    private final PagoProveedorDao pagoDao;
    private final CuentaPorPagarDao cuentaDao;
    private final CuentaPorPagarService cuentaService;
    private final ProveedorService proveedorService;

    public PagoProveedorService(PagoProveedorDao pagoDao, CuentaPorPagarDao cuentaDao,
                                CuentaPorPagarService cuentaService, ProveedorService proveedorService) {
        this.pagoDao = pagoDao;
        this.cuentaDao = cuentaDao;
        this.cuentaService = cuentaService;
        this.proveedorService = proveedorService;
    }

    /** COM-31: un pago puede cubrir varias cuentas; en cada una se cubre primero el interés. */
    public Resultado registrar(Solicitud solicitud) {
        Reglas.exigir(solicitud != null && solicitud.proveedorId() != null, "El proveedor es obligatorio");
        Reglas.exigir(solicitud.usuarioId() != null, "El usuario que registra el pago es obligatorio");
        Reglas.exigir(solicitud.cuentas() != null && !solicitud.cuentas().isEmpty(),
                "Indique al menos una cuenta por pagar");
        proveedorService.obtener(solicitud.proveedorId());
        cuentaService.actualizarIntereses(LocalDate.now());
        Set<Long> repetidas = new HashSet<>();
        solicitud.cuentas().forEach(a -> Reglas.exigir(a != null && a.cuentaPorPagarId() != null
                && repetidas.add(a.cuentaPorPagarId()), "Cada cuenta se indica una sola vez"));
        // Se bloquean en orden de id para que dos pagos simultáneos no se interbloqueen.
        List<Solicitud.Aplicacion> ordenadas = solicitud.cuentas().stream()
                .sorted(Comparator.comparing(Solicitud.Aplicacion::cuentaPorPagarId)).toList();
        List<DetallePagoProveedor> detalles = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (Solicitud.Aplicacion aplicacion : ordenadas) {
            DetallePagoProveedor detalle = aplicar(solicitud.proveedorId(), aplicacion);
            detalles.add(detalle);
            total = total.add(detalle.getMontoAplicado());
        }
        PagoProveedor pago = pagoDao.insertarPago(new PagoProveedor(null, solicitud.proveedorId(), LocalDate.now(),
                total, solicitud.usuarioId()));
        detalles.forEach(d -> pagoDao.insertarDetalle(d.conPago(pago.getPagoProveedorId())));
        cuentaDao.guardarCambios();
        return obtener(pago.getPagoProveedorId());
    }

    /** COM-32. */
    @Transactional(readOnly = true)
    public Resultado obtener(long pagoProveedorId) {
        PagoProveedor pago = Reglas.encontrado(pagoDao.getPago(pagoProveedorId),
                "Pago " + pagoProveedorId + " no encontrado");
        return new Resultado(pago, proveedorService.obtener(pago.getProveedorId()).getNombre(),
                pagoDao.detalles(pagoProveedorId));
    }

    /** COM-33. */
    @Transactional(readOnly = true)
    public Consulta consultar(Long proveedorId, String nombre, LocalDate desde, LocalDate hasta) {
        Reglas.periodo(desde, hasta);
        Long id = proveedorService.resolverId(proveedorId, nombre);
        Reglas.exigir(id != null, "Seleccione el proveedor por ID o por nombre");
        List<PagoProveedor> pagos = Reglas.conDatos(pagoDao.porProveedorYPeriodo(id, desde, hasta));
        return new Consulta(pagos, pagos.stream().map(PagoProveedor::getMonto)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    private DetallePagoProveedor aplicar(long proveedorId, Solicitud.Aplicacion aplicacion) {
        long cuentaId = aplicacion.cuentaPorPagarId();
        CuentaPorPagar cuenta = Reglas.encontrado(cuentaDao.buscarParaActualizar(cuentaId),
                "Cuenta por pagar " + cuentaId + " no encontrada");
        Reglas.exigir(cuenta.getProveedorId() == proveedorId, "La cuenta " + cuentaId + " es de otro proveedor");
        Reglas.exigir(cuenta.admitePagos(),
                "La cuenta " + cuentaId + " no admite pagos (estado " + cuenta.getEstado() + ")");
        Reglas.exigir(aplicacion.monto() != null && aplicacion.monto().signum() > 0,
                "El monto debe ser mayor a cero");
        BigDecimal monto = Dinero.redondear(aplicacion.monto());
        Reglas.exigir(monto.compareTo(cuenta.getSaldo()) <= 0,
                "El pago excede el saldo de la cuenta " + cuentaId + " (" + cuenta.getSaldo() + ")");
        BigDecimal aInteres = monto.min(cuenta.getInteresPendiente());
        cuenta.setInteresPagado(cuenta.getInteresPagado().add(aInteres));
        cuenta.setMontoPagado(cuenta.getMontoPagado().add(monto));
        cuenta.setEstado(cuenta.getSaldo().signum() == 0 ? EstadoCuentaPorPagar.PAGADA : EstadoCuentaPorPagar.PARCIAL);
        return new DetallePagoProveedor(null, null, cuentaId, monto, aInteres, monto.subtract(aInteres));
    }
}
