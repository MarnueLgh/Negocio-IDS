package mx.unam.fca.scvi.compras.aplicacion;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import mx.unam.fca.scvi.compras.infraestructura.CuentaPorPagarDao;
import mx.unam.fca.scvi.compras.infraestructura.OrdenCompraDao;
import mx.unam.fca.scvi.compras.dominio.ArticuloCompra;
import mx.unam.fca.scvi.compras.dominio.RecepcionRef;
import mx.unam.fca.scvi.compras.dominio.CuentaPorPagar;
import mx.unam.fca.scvi.compras.dominio.DetalleOrdenCompra;
import mx.unam.fca.scvi.compras.dominio.EstadoOrden;
import mx.unam.fca.scvi.compras.dominio.OrdenCompra;
import mx.unam.fca.scvi.compras.dominio.Proveedor;
import mx.unam.fca.scvi.compras.dominio.RecepcionOrden;
import mx.unam.fca.scvi.compras.dominio.TipoDescuento;
import mx.unam.fca.scvi.ventas.common.Dinero;
import mx.unam.fca.scvi.ventas.common.Reglas;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Órdenes de compra: alta, modificación, cancelación, consultas y verificación de lo recibido
 * (COM-08, COM-10 a COM-16).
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
public class OrdenCompraService {

    /** Datos para crear o modificar una orden. Al modificar se ignoran proveedor y fecha. */
    public record Solicitud(Long proveedorId, Long usuarioId, LocalDate fechaOrden, List<Linea> lineas) {
        /** Un artículo de la orden; el descuento es un importe sobre la línea. */
        public record Linea(Long articuloId, int cantidad, BigDecimal costo, BigDecimal descuento,
                            TipoDescuento tipoDescuento) {
        }
    }

    /** Orden completa (COM-12). excedeLimiteCredito es un aviso, no impide la orden. */
    public record Resultado(OrdenCompra orden, String proveedor, List<DetalleOrdenCompra> detalles,
                            boolean modificable, boolean excedeLimiteCredito) {
    }

    /** Renglón de la consulta de órdenes; cantidad y costo solo se llenan al filtrar por artículo. */
    public record Renglon(OrdenCompra orden, String proveedor, int numeroArticulos, Integer cantidadArticulo,
                          BigDecimal costoArticulo) {
    }

    /** Órdenes encontradas con sus totales. */
    public record Consulta(List<Renglon> ordenes, BigDecimal importeTotal, Integer cantidadTotalArticulo) {
    }

    /** Verificación por artículo: diferencia = solicitada - recibida. */
    public record Verificado(long articuloId, String codigo, String descripcion, int solicitada, int recibida,
                             int diferencia, LocalDate fechaRecepcion) {
    }

    /** Resultado de comparar lo solicitado contra lo recibido. */
    public record Verificacion(long ordenCompraId, String mensaje, boolean puedeRegistrarCompra,
                               List<Verificado> articulos) {
    }

    private final OrdenCompraDao ordenDao;
    private final CuentaPorPagarDao cuentaDao;
    private final ProveedorService proveedorService;
    private final InventarioComprasGateway inventario;

    public OrdenCompraService(OrdenCompraDao ordenDao, CuentaPorPagarDao cuentaDao,
                              ProveedorService proveedorService, InventarioComprasGateway inventario) {
        this.ordenDao = ordenDao;
        this.cuentaDao = cuentaDao;
        this.proveedorService = proveedorService;
        this.inventario = inventario;
    }

    /** COM-08: calcula la orden y su total sin guardarla, para mostrarla antes de confirmar. */
    @Transactional(readOnly = true)
    public Resultado vistaPrevia(Solicitud solicitud) {
        Proveedor proveedor = validarCabecera(solicitud);
        List<DetalleOrdenCompra> detalles = construirDetalles(solicitud.lineas(), null);
        OrdenCompra orden = nuevaOrden(solicitud, total(detalles));
        return new Resultado(orden, proveedor.getNombre(), detalles, true, excedeLimite(proveedor, orden.getTotal()));
    }

    /** COM-08. */
    public Resultado crear(Solicitud solicitud) {
        Proveedor proveedor = validarCabecera(solicitud);
        List<DetalleOrdenCompra> detalles = construirDetalles(solicitud.lineas(), null);
        boolean excede = excedeLimite(proveedor, total(detalles));
        OrdenCompra orden = ordenDao.insertarOrden(nuevaOrden(solicitud, total(detalles)));
        detalles.forEach(d -> ordenDao.insertarDetalle(d.conOrden(orden.getOrdenCompraId())));
        return new Resultado(orden, proveedor.getNombre(), ordenDao.detalles(orden.getOrdenCompraId()), true, excede);
    }

    /** COM-10: solo antes de que la surtan; mismas validaciones que en el alta. */
    public Resultado modificar(long ordenCompraId, Solicitud solicitud) {
        OrdenCompra orden = obtenerPendiente(ordenCompraId, "modificar");
        proveedorService.obtenerActivo(orden.getProveedorId());
        List<DetalleOrdenCompra> detalles = construirDetalles(solicitud.lineas(), ordenCompraId);
        ordenDao.borrarDetalles(ordenCompraId);
        detalles.forEach(d -> ordenDao.insertarDetalle(d.conOrden(ordenCompraId)));
        orden.setTotal(total(detalles));
        ordenDao.guardarCambios();
        return obtener(ordenCompraId);
    }

    /** COM-10: total recalculado antes de confirmar la modificación. */
    @Transactional(readOnly = true)
    public BigDecimal totalModificacion(long ordenCompraId, Solicitud solicitud) {
        proveedorService.obtenerActivo(obtenerPendiente(ordenCompraId, "modificar").getProveedorId());
        return total(construirDetalles(solicitud.lineas(), ordenCompraId));
    }

    /** COM-11: no se borra; guarda fecha, usuario y motivo. */
    public OrdenCompra cancelar(long ordenCompraId, Long usuarioId, String motivo) {
        OrdenCompra orden = obtenerPendiente(ordenCompraId, "cancelar");
        Reglas.exigir(usuarioId != null, "El usuario que cancela es obligatorio");
        orden.setMotivoCancelacion(motivoValido(motivo));
        orden.setUsuarioCancelacionId(usuarioId);
        orden.setFechaCancelacion(LocalDateTime.now());
        orden.setEstado(EstadoOrden.CANCELADA);
        ordenDao.guardarCambios();
        return orden;
    }

    /** COM-12. */
    @Transactional(readOnly = true)
    public Resultado obtener(long ordenCompraId) {
        OrdenCompra orden = buscar(ordenCompraId);
        return new Resultado(orden, proveedorService.obtener(orden.getProveedorId()).getNombre(),
                ordenDao.detalles(ordenCompraId), orden.getEstado() == EstadoOrden.PENDIENTE, false);
    }

    /**
     * Consulta única de órdenes (COM-13 pendientes por proveedor, COM-14 por artículo, COM-15 canceladas y
     * COM-16 con recepción). En las canceladas el periodo se aplica a la fecha de cancelación.
     */
    @Transactional(readOnly = true)
    public Consulta consultar(Long proveedorId, Long articuloId, EstadoOrden estado, LocalDate desde,
                              LocalDate hasta) {
        if (desde != null || hasta != null) {
            Reglas.periodo(desde, hasta);
        }
        if (proveedorId != null) {
            proveedorService.obtener(proveedorId);
        }
        if (articuloId != null) {
            Reglas.existe(inventario.buscarPorId(articuloId));
        }
        List<Renglon> renglones = new ArrayList<>();
        for (OrdenCompra orden : ordenDao.buscar(proveedorId, articuloId, estado, desde, hasta)) {
            List<DetalleOrdenCompra> detalles = ordenDao.detalles(orden.getOrdenCompraId());
            DetalleOrdenCompra delArticulo = detalles.stream()
                    .filter(d -> d.getArticuloId().equals(articuloId)).findFirst().orElse(null);
            renglones.add(new Renglon(orden, proveedorService.obtener(orden.getProveedorId()).getNombre(),
                    detalles.size(), delArticulo == null ? null : delArticulo.getCantidad(),
                    delArticulo == null ? null : delArticulo.getCostoUnitario()));
        }
        Reglas.conDatos(renglones);
        BigDecimal importe = renglones.stream().map(r -> r.orden().getTotal())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        Integer cantidad = articuloId == null ? null
                : renglones.stream().mapToInt(Renglon::cantidadArticulo).sum();
        return new Consulta(renglones, importe, cantidad);
    }

    /**
     * Liga recepciones registradas por Inventario con la orden y la marca como surtida. Existe porque la
     * recepción de Inventario todavía no guarda a qué orden de compra corresponde.
     */
    public Verificacion ligarRecepciones(long ordenCompraId, List<Long> recepcionIds) {
        OrdenCompra orden = buscar(ordenCompraId);
        Reglas.exigir(orden.getEstado() == EstadoOrden.PENDIENTE || orden.getEstado() == EstadoOrden.SURTIDA,
                "La orden no admite recepciones (estado " + orden.getEstado() + ")");
        Reglas.exigir(recepcionIds != null && !recepcionIds.isEmpty(), "Indique al menos una recepción");
        Set<Long> articulos = new HashSet<>();
        ordenDao.detalles(ordenCompraId).forEach(d -> articulos.add(d.getArticuloId()));
        for (Long recepcionId : recepcionIds) {
            Reglas.exigir(recepcionId != null, "La recepción es obligatoria");
            RecepcionRef recepcion = Reglas.encontrado(inventario.buscarRecepcion(recepcionId),
                    "Recepción " + recepcionId + " no encontrada");
            Reglas.exigir(ordenDao.buscarRecepcion(recepcionId).isEmpty(),
                    "La recepción " + recepcionId + " ya está ligada a una orden");
            Reglas.exigir(articulos.contains(recepcion.articuloId()),
                    "La recepción " + recepcionId + " es de un artículo que no está en la orden");
            Reglas.exigir(!recepcion.fechaRecepcion().isBefore(orden.getFechaOrden()),
                    "La recepción " + recepcionId + " es anterior a la orden");
            ordenDao.insertarRecepcion(new RecepcionOrden(null, ordenCompraId, recepcionId));
        }
        orden.setEstado(EstadoOrden.SURTIDA);
        ordenDao.guardarCambios();
        return verificar(ordenCompraId);
    }

    /** COM-16: lo solicitado contra lo recibido en buen estado, según Inventario. */
    @Transactional(readOnly = true)
    public Verificacion verificar(long ordenCompraId) {
        OrdenCompra orden = buscar(ordenCompraId);
        List<RecepcionRef> recepciones = recepciones(ordenCompraId);
        List<Verificado> articulos = new ArrayList<>();
        for (DetalleOrdenCompra d : ordenDao.detalles(ordenCompraId)) {
            List<RecepcionRef> propias = recepciones.stream()
                    .filter(r -> r.articuloId() == d.getArticuloId()).toList();
            int recibida = propias.stream().filter(RecepcionRef::enBuenEstado).mapToInt(RecepcionRef::cantidad).sum();
            LocalDate fecha = propias.stream().map(RecepcionRef::fechaRecepcion)
                    .max(LocalDate::compareTo).orElse(null);
            articulos.add(new Verificado(d.getArticuloId(), d.getCodigo(), d.getDescripcion(), d.getCantidad(),
                    recibida, d.getCantidad() - recibida, fecha));
        }
        boolean hayMercancia = articulos.stream().anyMatch(a -> a.recibida() > 0);
        String mensaje = recepciones.isEmpty() ? "Pendiente de surtido" : "Con recepción registrada";
        return new Verificacion(ordenCompraId, mensaje,
                orden.getEstado() == EstadoOrden.SURTIDA && hayMercancia, articulos);
    }

    /** Recepciones de Inventario ligadas a la orden. */
    @Transactional(readOnly = true)
    public List<RecepcionRef> recepciones(long ordenCompraId) {
        return ordenDao.recepciones(ordenCompraId).stream()
                .map(r -> Reglas.encontrado(inventario.buscarRecepcion(r.getRecepcionId()),
                        "Recepción " + r.getRecepcionId() + " no encontrada"))
                .toList();
    }

    private OrdenCompra buscar(long ordenCompraId) {
        return Reglas.encontrado(ordenDao.getOrden(ordenCompraId),
                "Orden de compra " + ordenCompraId + " no encontrada");
    }

    private OrdenCompra obtenerPendiente(long ordenCompraId, String accion) {
        OrdenCompra orden = buscar(ordenCompraId);
        Reglas.exigir(orden.getEstado() == EstadoOrden.PENDIENTE,
                "No se puede " + accion + " una orden en estado " + orden.getEstado());
        return orden;
    }

    private String motivoValido(String motivo) {
        String limpio = Reglas.texto(motivo, "motivo");
        Reglas.exigir(limpio.length() <= 200, "El motivo admite máximo 200 caracteres");
        return limpio;
    }

    private Proveedor validarCabecera(Solicitud solicitud) {
        Reglas.exigir(solicitud != null && solicitud.proveedorId() != null, "El proveedor es obligatorio");
        Reglas.exigir(solicitud.usuarioId() != null, "El usuario que genera la orden es obligatorio");
        Reglas.exigir(solicitud.fechaOrden() == null || !solicitud.fechaOrden().isAfter(LocalDate.now()),
                "La fecha de la orden no puede ser futura");
        return proveedorService.obtenerActivo(solicitud.proveedorId());
    }

    private OrdenCompra nuevaOrden(Solicitud solicitud, BigDecimal total) {
        LocalDate fecha = solicitud.fechaOrden() == null ? LocalDate.now() : solicitud.fechaOrden();
        return new OrdenCompra(null, fecha, solicitud.proveedorId(), solicitud.usuarioId(), total,
                EstadoOrden.PENDIENTE, null, null, null);
    }

    private List<DetalleOrdenCompra> construirDetalles(List<Solicitud.Linea> lineas, Long ordenQueSeModifica) {
        Reglas.exigir(lineas != null && !lineas.isEmpty(), "La orden debe tener al menos un artículo");
        Set<Long> repetidos = new HashSet<>();
        List<DetalleOrdenCompra> detalles = new ArrayList<>();
        for (Solicitud.Linea linea : lineas) {
            Reglas.exigir(linea != null && linea.articuloId() != null, "Cada línea necesita un artículo");
            Reglas.exigir(repetidos.add(linea.articuloId()),
                    "El artículo " + linea.articuloId() + " está repetido en la orden");
            ArticuloCompra articulo = Reglas.encontrado(inventario.buscarPorId(linea.articuloId()),
                    "Artículo " + linea.articuloId() + " no encontrado");
            Reglas.exigir(articulo.activo(), "El artículo " + articulo.codigo() + " está inactivo");
            Reglas.exigir(linea.cantidad() > 0, "La cantidad debe ser mayor a cero");
            validarMaximo(articulo, linea.cantidad(), ordenQueSeModifica);
            Reglas.exigir(linea.costo() != null && linea.costo().signum() > 0, "El costo debe ser mayor a cero");
            BigDecimal costo = Dinero.redondear(linea.costo());
            BigDecimal bruto = Dinero.importe(costo, linea.cantidad());
            BigDecimal descuento = Dinero.redondear(linea.descuento() == null ? BigDecimal.ZERO : linea.descuento());
            Reglas.exigir(descuento.signum() >= 0 && descuento.compareTo(bruto) < 0,
                    "El descuento debe ser menor al importe de la línea y no negativo");
            Reglas.exigir(descuento.signum() == 0 || linea.tipoDescuento() != null,
                    "Indique si el descuento es por CANTIDAD o por OFERTA");
            detalles.add(new DetalleOrdenCompra(null, null, articulo.articuloId(), articulo.codigo(),
                    articulo.nombre(), linea.cantidad(), costo, descuento,
                    descuento.signum() == 0 ? null : linea.tipoDescuento(), bruto.subtract(descuento)));
        }
        return detalles;
    }

    /** Existencias + lo que ya viene en otras órdenes pendientes + lo pedido no debe rebasar el máximo. */
    private void validarMaximo(ArticuloCompra articulo, int cantidad, Long ordenQueSeModifica) {
        int enCamino = ordenDao.buscar(null, articulo.articuloId(), EstadoOrden.PENDIENTE, null, null).stream()
                .filter(o -> !o.getOrdenCompraId().equals(ordenQueSeModifica))
                .flatMap(o -> ordenDao.detalles(o.getOrdenCompraId()).stream())
                .filter(d -> d.getArticuloId() == articulo.articuloId())
                .mapToInt(DetalleOrdenCompra::getCantidad)
                .sum();
        long resultante = (long) articulo.existencias() + enCamino + cantidad;
        Reglas.exigir(resultante <= articulo.existenciasMaximas(), "El artículo " + articulo.codigo()
                + " rebasaría su máximo de " + articulo.existenciasMaximas() + " (existencias "
                + articulo.existencias() + ", en camino " + enCamino + ")");
    }

    private boolean excedeLimite(Proveedor proveedor, BigDecimal total) {
        if (proveedor.getDiasCredito() == 0) {
            return false;
        }
        BigDecimal deuda = cuentaDao.pendientes(proveedor.getProveedorId(), null, null).stream()
                .map(CuentaPorPagar::getSaldo)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return deuda.add(total).compareTo(proveedor.getLimiteCredito()) > 0;
    }

    private BigDecimal total(List<DetalleOrdenCompra> detalles) {
        return detalles.stream().map(DetalleOrdenCompra::getImporte).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
