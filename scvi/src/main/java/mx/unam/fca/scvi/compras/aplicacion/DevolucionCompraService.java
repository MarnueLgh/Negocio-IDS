package mx.unam.fca.scvi.compras.aplicacion;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import mx.unam.fca.scvi.compras.infraestructura.CompraDao;
import mx.unam.fca.scvi.compras.infraestructura.DevolucionCompraDao;
import mx.unam.fca.scvi.compras.dominio.Compra;
import mx.unam.fca.scvi.compras.dominio.DetalleCompra;
import mx.unam.fca.scvi.compras.dominio.DetalleDevolucionCompra;
import mx.unam.fca.scvi.compras.dominio.DevolucionCompra;
import mx.unam.fca.scvi.compras.dominio.EstadoCompra;
import mx.unam.fca.scvi.ventas.common.Reglas;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Devoluciones sobre compra (COM-20). La compra original no se modifica.
 *
 * Subsistema: Compras.
 *
 * @author Álvarez Aguilar Saúl Antonio Equipo 2
 * @author Pérez Flores Roberto Carlos Equipo 2
 * @author Pérez Muñoz Diego Equipo 2
 *
 * Fecha creación: 29-11-2026
 *
 * Fecha modificación: 17-12-2026
 *
 * Contacto en caso de fallos: Diego_prmz
 */
@Service
@Transactional
public class DevolucionCompraService {

    /** Datos para registrar una devolución sobre una compra. */
    public record Solicitud(Long usuarioId, String motivo, List<Linea> lineas) {
        public record Linea(Long articuloId, int cantidad) {
        }
    }

    /** Devolución registrada con sus partidas. */
    public record Resultado(DevolucionCompra devolucion, List<DetalleDevolucionCompra> detalles) {
    }

    private final DevolucionCompraDao devolucionDao;
    private final CompraDao compraDao;
    private final CuentaPorPagarService cuentaService;
    private final InventarioComprasGateway inventario;

    public DevolucionCompraService(DevolucionCompraDao devolucionDao, CompraDao compraDao,
                                   CuentaPorPagarService cuentaService, InventarioComprasGateway inventario) {
        this.devolucionDao = devolucionDao;
        this.compraDao = compraDao;
        this.cuentaService = cuentaService;
        this.inventario = inventario;
    }

    /** Calcula la devolución y su total sin guardar. */
    @Transactional(readOnly = true)
    public Resultado vistaPrevia(long compraId, Solicitud solicitud) {
        Compra compra = Reglas.encontrado(compraDao.getCompra(compraId), "Compra " + compraId + " no encontrada");
        return calcular(compra, solicitud);
    }

    /** Registra la devolución, baja existencias y cancela el importe devuelto de las cuentas por pagar. */
    public Resultado registrar(long compraId, Solicitud solicitud) {
        Compra compra = Reglas.encontrado(compraDao.getCompraParaActualizar(compraId),
                "Compra " + compraId + " no encontrada");
        Resultado calculo = calcular(compra, solicitud);
        DevolucionCompra devolucion = calculo.devolucion();
        devolucion.setSaldoAFavor(cuentaService.aplicarDevolucion(compraId, devolucion.getTotal(),
                devolucion.getUsuarioId(), devolucion.getMotivo()));
        devolucionDao.insertarDevolucion(devolucion);
        List<DetalleDevolucionCompra> guardados = new ArrayList<>();
        for (DetalleDevolucionCompra detalle : calculo.detalles()) {
            DetalleDevolucionCompra conId = detalle.conDevolucion(devolucion.getDevolucionCompraId());
            devolucionDao.insertarDetalle(conId);
            guardados.add(conId);
        }
        // Inventario va al final: InventarioAPI limpia el contexto de JPA y un cambio posterior se perdería.
        calculo.detalles().forEach(d -> inventario.descontar(d.getArticuloId(), d.getCantidad()));
        return new Resultado(devolucion, guardados);
    }

    private Resultado calcular(Compra compra, Solicitud solicitud) {
        Reglas.exigir(compra.getEstado() == EstadoCompra.REGISTRADA, "No hay devoluciones sobre una compra cancelada");
        Reglas.exigir(solicitud != null && solicitud.usuarioId() != null, "El usuario es obligatorio");
        String motivo = Reglas.texto(solicitud.motivo(), "motivo");
        Reglas.exigir(motivo.length() <= 200, "El motivo admite máximo 200 caracteres");
        Reglas.exigir(solicitud.lineas() != null && !solicitud.lineas().isEmpty(),
                "Indique al menos un artículo a devolver");
        List<DetalleCompra> comprados = compraDao.detalles(compra.getCompraId());
        List<DetalleDevolucionCompra> previas = devolucionDao.detallesPorCompra(compra.getCompraId());
        Set<Long> repetidos = new HashSet<>();
        List<DetalleDevolucionCompra> detalles = new ArrayList<>();
        for (Solicitud.Linea linea : solicitud.lineas()) {
            Reglas.exigir(linea != null && linea.articuloId() != null && repetidos.add(linea.articuloId()),
                    "Cada artículo se indica una sola vez");
            DetalleCompra comprado = comprados.stream()
                    .filter(d -> d.getArticuloId().equals(linea.articuloId())).findFirst().orElse(null);
            Reglas.exigir(comprado != null, "El artículo " + linea.articuloId() + " no pertenece a la compra");
            detalles.add(detalle(comprado, linea.cantidad(), previas));
        }
        BigDecimal total = detalles.stream().map(DetalleDevolucionCompra::getImporte)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new Resultado(new DevolucionCompra(null, compra.getCompraId(), LocalDateTime.now(),
                solicitud.usuarioId(), motivo, total, BigDecimal.ZERO), detalles);
    }

    /** El importe respeta el costo neto de compra; la última devolución de la línea absorbe el redondeo. */
    private DetalleDevolucionCompra detalle(DetalleCompra comprado, int cantidad,
                                            List<DetalleDevolucionCompra> previas) {
        List<DetalleDevolucionCompra> anteriores = previas.stream()
                .filter(d -> d.getArticuloId().equals(comprado.getArticuloId())).toList();
        int devuelta = anteriores.stream().mapToInt(DetalleDevolucionCompra::getCantidad).sum();
        int disponible = comprado.getCantidad() - devuelta;
        Reglas.exigir(cantidad > 0 && cantidad <= disponible, "Del artículo " + comprado.getCodigo()
                + " se pueden devolver de 1 a " + disponible + " unidades");
        BigDecimal neto = comprado.getImporte()
                .divide(BigDecimal.valueOf(comprado.getCantidad()), 2, RoundingMode.HALF_UP);
        BigDecimal yaImporte = anteriores.stream().map(DetalleDevolucionCompra::getImporte)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal importe = cantidad == disponible ? comprado.getImporte().subtract(yaImporte)
                : comprado.getImporte().multiply(BigDecimal.valueOf(cantidad))
                        .divide(BigDecimal.valueOf(comprado.getCantidad()), 2, RoundingMode.HALF_UP);
        return new DetalleDevolucionCompra(null, null, comprado.getArticuloId(), cantidad, neto, importe);
    }
}
