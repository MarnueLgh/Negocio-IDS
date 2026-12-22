package mx.unam.fca.scvi.compras.aplicacion;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import mx.unam.fca.scvi.compras.infraestructura.CompraDao;
import mx.unam.fca.scvi.compras.infraestructura.CuentaPorPagarDao;
import mx.unam.fca.scvi.compras.infraestructura.DevolucionCompraDao;
import mx.unam.fca.scvi.compras.infraestructura.OrdenCompraDao;
import mx.unam.fca.scvi.compras.dominio.RecepcionRef;
import mx.unam.fca.scvi.compras.dominio.Compra;
import mx.unam.fca.scvi.compras.dominio.CuentaPorPagar;
import mx.unam.fca.scvi.compras.dominio.DetalleCompra;
import mx.unam.fca.scvi.compras.dominio.DetalleDevolucionCompra;
import mx.unam.fca.scvi.compras.dominio.DetalleOrdenCompra;
import mx.unam.fca.scvi.compras.dominio.DevolucionCompra;
import mx.unam.fca.scvi.compras.dominio.EstadoCompra;
import mx.unam.fca.scvi.compras.dominio.EstadoOrden;
import mx.unam.fca.scvi.compras.dominio.OrdenCompra;
import mx.unam.fca.scvi.compras.dominio.Proveedor;
import mx.unam.fca.scvi.ventas.common.Dinero;
import mx.unam.fca.scvi.ventas.common.Reglas;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Compras: registro desde una orden surtida, detalle, cancelación y consultas (COM-17 a COM-19 y
 * COM-21 a COM-24). Una compra registrada no se edita.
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
public class CompraService {

    /** Datos para registrar la compra de una orden. */
    public record Solicitud(Long ordenCompraId, String numeroFactura, Long usuarioId) {
    }

    /** Lo que se va a registrar, para mostrar el total antes de confirmar. */
    public record VistaPrevia(Compra compra, List<DetalleCompra> detalles) {
    }

    /** Detalle completo de una compra (COM-18). */
    public record Resultado(Compra compra, String proveedor, List<DetalleCompra> detalles,
                            List<CuentaPorPagar> cuentas, List<DevolucionCompra> devoluciones) {
    }

    /** importePagadoPorRecuperar: pagos ya hechos de la compra cancelada. */
    public record Cancelacion(Compra compra, BigDecimal importePagadoPorRecuperar) {
    }

    /** cantidad, costoUnitario e importe son los del artículo cuando se filtra por artículo. */
    public record Renglon(Compra compra, String proveedor, boolean cancelada, BigDecimal totalDevuelto,
                          Integer cantidad, BigDecimal costoUnitario, BigDecimal importe) {
    }

    /** Los totales de compra no suman las canceladas; importeCancelado las suma aparte. */
    public record Consulta(List<Renglon> compras, BigDecimal importeTotal, BigDecimal importeCancelado,
                           Integer cantidadTotalArticulo) {
    }

    private final CompraDao compraDao;
    private final OrdenCompraDao ordenDao;
    private final CuentaPorPagarDao cuentaDao;
    private final DevolucionCompraDao devolucionDao;
    private final OrdenCompraService ordenService;
    private final CuentaPorPagarService cuentaService;
    private final ProveedorService proveedorService;
    private final InventarioComprasGateway inventario;

    public CompraService(CompraDao compraDao, OrdenCompraDao ordenDao, CuentaPorPagarDao cuentaDao,
                         DevolucionCompraDao devolucionDao, OrdenCompraService ordenService,
                         CuentaPorPagarService cuentaService, ProveedorService proveedorService,
                         InventarioComprasGateway inventario) {
        this.compraDao = compraDao;
        this.ordenDao = ordenDao;
        this.cuentaDao = cuentaDao;
        this.devolucionDao = devolucionDao;
        this.ordenService = ordenService;
        this.cuentaService = cuentaService;
        this.proveedorService = proveedorService;
        this.inventario = inventario;
    }

    /** COM-17: cantidades recibidas, costos y total, sin guardar. */
    @Transactional(readOnly = true)
    public VistaPrevia vistaPrevia(long ordenCompraId) {
        OrdenCompra orden = ordenSurtida(ordenCompraId);
        List<RecepcionRef> recepciones = ordenService.recepciones(ordenCompraId).stream()
                .filter(RecepcionRef::enBuenEstado).toList();
        List<DetalleCompra> detalles = new ArrayList<>();
        for (DetalleOrdenCompra pedido : ordenDao.detalles(ordenCompraId)) {
            int recibida = recepciones.stream().filter(r -> r.articuloId() == pedido.getArticuloId())
                    .mapToInt(RecepcionRef::cantidad).sum();
            if (recibida > 0) {
                detalles.add(detalleRecibido(pedido, recibida));
            }
        }
        Reglas.exigir(!detalles.isEmpty(), "Inventario no ha recibido mercancía en buen estado de esta orden");
        LocalDate fechaRecepcion = recepciones.stream().map(RecepcionRef::fechaRecepcion)
                .max(LocalDate::compareTo).orElseThrow();
        BigDecimal total = detalles.stream().map(DetalleCompra::getImporte).reduce(BigDecimal.ZERO, BigDecimal::add);
        Compra compra = new Compra(null, ordenCompraId, orden.getProveedorId(), null, orden.getFechaOrden(),
                fechaRecepcion, LocalDate.now(), total, EstadoCompra.REGISTRADA, null, null, null, null);
        return new VistaPrevia(compra, detalles);
    }

    /** COM-17 y COM-25: registra la compra y genera sus cuentas por pagar en la misma transacción. */
    public Resultado registrar(Solicitud solicitud) {
        Reglas.exigir(solicitud != null && solicitud.ordenCompraId() != null,
                "Toda compra debe provenir de una orden de compra");
        Reglas.exigir(solicitud.usuarioId() != null, "El usuario que registra es obligatorio");
        String factura = Reglas.texto(solicitud.numeroFactura(), "numeroFactura");
        Reglas.exigir(factura.length() <= 40, "El número de factura admite máximo 40 caracteres");
        VistaPrevia previa = vistaPrevia(solicitud.ordenCompraId());
        Compra compra = previa.compra();
        Reglas.exigir(compraDao.buscarPorFactura(compra.getProveedorId(), factura).isEmpty(),
                "La factura " + factura + " de ese proveedor ya está registrada");
        compra.setNumeroFactura(factura);
        compra.setUsuarioId(solicitud.usuarioId());
        compraDao.insertarCompra(compra);
        previa.detalles().forEach(d -> compraDao.insertarDetalle(d.conCompra(compra.getCompraId())));
        cuentaService.generar(compra, proveedorService.obtener(compra.getProveedorId()));
        ordenDao.getOrden(solicitud.ordenCompraId()).orElseThrow().setEstado(EstadoOrden.COMPRADA);
        ordenDao.guardarCambios();
        return obtener(compra.getCompraId());
    }

    /** COM-18. */
    @Transactional(readOnly = true)
    public Resultado obtener(long compraId) {
        Compra compra = Reglas.encontrado(compraDao.getCompra(compraId), "Compra " + compraId + " no encontrada");
        return new Resultado(compra, proveedorService.obtener(compra.getProveedorId()).getNombre(),
                compraDao.detalles(compraId), cuentaDao.porCompra(compraId), devolucionDao.porCompra(compraId));
    }

    /** COM-19: no borra; pide a Inventario bajar lo que seguía en existencias y cancela las cuentas abiertas. */
    public Cancelacion cancelar(long compraId, Long usuarioId, String motivo) {
        Compra compra = Reglas.encontrado(compraDao.getCompraParaActualizar(compraId),
                "Compra " + compraId + " no encontrada");
        Reglas.exigir(compra.getEstado() != EstadoCompra.CANCELADA, "La compra ya está cancelada");
        Reglas.exigir(usuarioId != null, "El usuario que cancela es obligatorio");
        String limpio = Reglas.texto(motivo, "motivo");
        Reglas.exigir(limpio.length() <= 200, "El motivo admite máximo 200 caracteres");
        List<DetalleDevolucionCompra> devueltos = devolucionDao.detallesPorCompra(compraId);
        List<DetalleCompra> detalles = compraDao.detalles(compraId);
        BigDecimal porRecuperar = cuentaService.cancelarPorCompra(compraId, usuarioId, limpio);
        compra.setEstado(EstadoCompra.CANCELADA);
        compra.setFechaCancelacion(LocalDateTime.now());
        compra.setUsuarioCancelacionId(usuarioId);
        compra.setMotivoCancelacion(limpio);
        compraDao.guardarCambios();
        // Inventario va al final: InventarioAPI limpia el contexto de JPA y un cambio posterior se perdería.
        // Si Inventario rechaza el descuento, la transacción completa se deshace.
        for (DetalleCompra detalle : detalles) {
            int yaDevuelta = devueltos.stream().filter(d -> d.getArticuloId().equals(detalle.getArticuloId()))
                    .mapToInt(DetalleDevolucionCompra::getCantidad).sum();
            if (detalle.getCantidad() > yaDevuelta) {
                inventario.descontar(detalle.getArticuloId(), detalle.getCantidad() - yaDevuelta);
            }
        }
        return new Cancelacion(compra, porRecuperar);
    }

    /**
     * Consulta única de compras (COM-21 por periodo, COM-22 por artículo, COM-23 por proveedor y COM-24
     * canceladas). Con estado CANCELADA el periodo se aplica a la fecha de cancelación.
     */
    @Transactional(readOnly = true)
    public Consulta consultar(LocalDate desde, LocalDate hasta, Long proveedorId, String nombre, Long articuloId,
                              EstadoCompra estado) {
        Reglas.periodo(desde, hasta);
        Long proveedor = proveedorService.resolverId(proveedorId, nombre);
        if (articuloId != null) {
            Reglas.existe(inventario.buscarPorId(articuloId));
        }
        List<Renglon> renglones = compraDao.buscar(desde, hasta, proveedor, articuloId, estado).stream()
                .map(c -> renglon(c, articuloId))
                .toList();
        Reglas.conDatos(renglones);
        BigDecimal vigente = renglones.stream().filter(r -> !r.cancelada())
                .map(r -> articuloId == null ? r.compra().getTotal() : r.importe())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal cancelado = renglones.stream().filter(Renglon::cancelada)
                .map(r -> articuloId == null ? r.compra().getTotal() : r.importe())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        Integer cantidad = articuloId == null ? null
                : renglones.stream().filter(r -> !r.cancelada()).mapToInt(Renglon::cantidad).sum();
        return new Consulta(renglones, vigente, cancelado, cantidad);
    }

    private Renglon renglon(Compra compra, Long articuloId) {
        DetalleCompra detalle = compraDao.detalles(compra.getCompraId()).stream()
                .filter(d -> d.getArticuloId().equals(articuloId)).findFirst().orElse(null);
        BigDecimal devuelto = devolucionDao.porCompra(compra.getCompraId()).stream()
                .map(DevolucionCompra::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new Renglon(compra, proveedorService.obtener(compra.getProveedorId()).getNombre(),
                compra.getEstado() == EstadoCompra.CANCELADA, devuelto,
                detalle == null ? null : detalle.getCantidad(),
                detalle == null ? null : detalle.getCostoUnitario(),
                detalle == null ? null : detalle.getImporte());
    }

    private OrdenCompra ordenSurtida(long ordenCompraId) {
        OrdenCompra orden = Reglas.encontrado(ordenDao.getOrden(ordenCompraId),
                "Orden de compra " + ordenCompraId + " no encontrada");
        Reglas.exigir(orden.getEstado() == EstadoOrden.SURTIDA, "Solo se registra la compra de una orden con "
                + "recepción de Inventario (estado actual " + orden.getEstado() + ")");
        return orden;
    }

    /** Si se recibió menos de lo pedido, el descuento de la línea se aplica en la misma proporción. */
    private DetalleCompra detalleRecibido(DetalleOrdenCompra pedido, int recibida) {
        int conDescuento = Math.min(recibida, pedido.getCantidad());
        BigDecimal descuento = pedido.getDescuento().multiply(BigDecimal.valueOf(conDescuento))
                .divide(BigDecimal.valueOf(pedido.getCantidad()), 2, RoundingMode.HALF_UP);
        BigDecimal importe = Dinero.importe(pedido.getCostoUnitario(), recibida).subtract(descuento);
        return new DetalleCompra(null, null, pedido.getArticuloId(), pedido.getCodigo(), pedido.getDescripcion(),
                recibida, pedido.getCostoUnitario(), descuento, importe);
    }
}
