package mx.unam.fca.scvi.ventas.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import mx.unam.fca.scvi.ventas.common.Dinero;
import mx.unam.fca.scvi.ventas.common.Reglas;
import mx.unam.fca.scvi.ventas.dao.CuentaPorCobrarDao;
import mx.unam.fca.scvi.ventas.dao.PedidoDao;
import mx.unam.fca.scvi.ventas.integracion.ArticuloRef;
import mx.unam.fca.scvi.ventas.integracion.InventarioGateway;
import mx.unam.fca.scvi.ventas.model.Cliente;
import mx.unam.fca.scvi.ventas.model.DetallePedido;
import mx.unam.fca.scvi.ventas.model.Empleado;
import mx.unam.fca.scvi.ventas.model.EstadoPedido;
import mx.unam.fca.scvi.ventas.model.Pedido;
import mx.unam.fca.scvi.ventas.model.ResumenPedido;
import mx.unam.fca.scvi.ventas.model.SentidoOrden;
import mx.unam.fca.scvi.ventas.model.TipoEmpleado;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Venta no directa. El pedido no descuenta inventario: se descuenta hasta la entrega (parcial si falta stock;
 * lo no surtido queda pendiente). Un pedido no puede exceder el inventario salvo que se prometa con anticipación.
 * Las líneas de un pedido pendiente se pueden modificar sin afectar lo ya entregado (V-34).
 *
 * Subsistema: Ventas.
 *
 * @author Álvarez Aguilar Saúl Antonio Equipo 2
 * @author Pérez Flores Roberto Carlos Equipo 2
 * @author Pérez Muñoz Diego Equipo 2
 * @author González Cruz Daniel Equipo 3
 *
 * Fecha creación: 15-11-2026
 *
 * Fecha modificación: 21-12-2026
 *
 * Contacto en caso de fallos: Diego_prmz
 */
@Service
@Transactional
public class PedidoService {

    public record Solicitud(Long clienteId, Long vendedorId, Integer diasCredito, LocalDate fechaEntrega,
                            List<Linea> lineas) {

        public record Linea(String codigo, int cantidad, boolean promesa) {
        }
    }

    public record Resultado(Pedido pedido, List<DetallePedido> detalles) {
    }

    private final PedidoDao pedidoDao;
    private final CuentaPorCobrarDao cuentaDao;
    private final InventarioGateway inventario;
    private final ClienteService clienteService;
    private final EmpleadoService empleadoService;

    public PedidoService(PedidoDao pedidoDao, CuentaPorCobrarDao cuentaDao, InventarioGateway inventario,
                         ClienteService clienteService, EmpleadoService empleadoService) {
        this.pedidoDao = pedidoDao;
        this.cuentaDao = cuentaDao;
        this.inventario = inventario;
        this.clienteService = clienteService;
        this.empleadoService = empleadoService;
    }

    public Resultado crear(Solicitud s) {
        Reglas.exigir(s.clienteId() != null && s.vendedorId() != null, "El cliente y el vendedor son obligatorios");
        Reglas.exigir(s.lineas() != null && !s.lineas().isEmpty(), "El pedido debe incluir al menos un artículo");
        Reglas.exigir(s.fechaEntrega() != null, "La fecha de entrega es obligatoria: se define al hacer el pedido");
        LocalDate hoy = LocalDate.now();
        Reglas.exigir(!s.fechaEntrega().isBefore(hoy), "La fecha de entrega no puede ser anterior a hoy");

        Cliente cliente = clienteService.obtener(s.clienteId());
        Reglas.exigir(cliente.isActivo(), "El cliente está dado de baja");
        Empleado vendedor = empleadoService.obtener(TipoEmpleado.VENDEDOR, s.vendedorId());
        Reglas.exigir(vendedor.isActivo(), "El vendedor está dado de baja");
        Reglas.exigir(cliente.getZonaId().equals(vendedor.getZonaId()),
                "Solo se puede vender a clientes de la misma zona del vendedor");

        int dias = s.diasCredito() == null ? cliente.getDiasCredito() : s.diasCredito();
        Reglas.exigir(dias >= 0 && dias <= cliente.getDiasCredito(),
                "Los días de crédito deben estar entre 0 y " + cliente.getDiasCredito() + " (los otorgados al cliente)");

        List<DetallePedido> detalles = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        for (Solicitud.Linea linea : s.lineas()) {
            Reglas.exigir(linea.codigo() != null && !linea.codigo().isBlank(), "El código del artículo es obligatorio");
            Reglas.exigir(linea.cantidad() > 0, "La cantidad de " + linea.codigo() + " debe ser mayor a cero");
            ArticuloRef articulo = buscarArticulo(linea.codigo());
            validarExistencias(articulo, linea.cantidad(), linea.promesa(), s.fechaEntrega());
            BigDecimal importe = Dinero.importe(articulo.precio(), linea.cantidad());
            subtotal = subtotal.add(importe);
            detalles.add(new DetallePedido(null, null, articulo.articuloId(), articulo.codigo(), articulo.nombre(),
                    linea.cantidad(), linea.cantidad(), articulo.precio(), importe, linea.promesa()));
        }
        BigDecimal iva = Dinero.iva(subtotal);
        BigDecimal total = subtotal.add(iva);

        validarLimiteCredito(cliente, dias, total);

        Pedido pedido = pedidoDao.insertarPedido(new Pedido(null, hoy, s.fechaEntrega(), cliente.getClienteId(),
                vendedor.getEmpleadoId(), dias, subtotal, iva, total, EstadoPedido.PENDIENTE));
        for (DetallePedido d : detalles) {
            pedidoDao.insertarDetalle(d.conPedido(pedido.getPedidoId()));
        }
        return obtener(pedido.getPedidoId());
    }

    /**
     * Sustituye las líneas de un pedido pendiente por las indicadas (V-34): las que coinciden con un artículo del
     * pedido cambian de cantidad, las nuevas se agregan y las que no se envían se quitan.
     * Los artículos que ya estaban conservan el precio pactado; los nuevos toman el precio vigente.
     * Lo ya entregado no se puede quitar ni reducir, y si ya no queda nada por surtir el pedido pasa a ENTREGADO.
     * Modifica las tablas Pedido y DetallePedido en una sola transacción; no mueve inventario.
     *
     * @param pedidoId identificador del pedido.
     * @param lineas   lista completa de artículos que debe tener el pedido, sin artículos repetidos.
     * @return pedido con sus importes recalculados y sus líneas actualizadas.
     * @throws mx.unam.fca.scvi.ventas.common.NoEncontradoException si el pedido o un artículo no existe.
     * @throws mx.unam.fca.scvi.ventas.common.ReglaNegocioException si el pedido no está pendiente, el cliente está
     *         dado de baja, las líneas son inválidas, faltan existencias o se excede el límite de crédito.
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    public Resultado actualizarLineas(long pedidoId, List<Solicitud.Linea> lineas) {
        Pedido pedido = obtenerPedidoConBloqueo(pedidoId);
        Reglas.exigir(pedido.getEstado() == EstadoPedido.PENDIENTE,
                "Solo se modifican pedidos pendientes (estado actual: " + pedido.getEstado() + ")");
        Reglas.exigir(lineas != null && !lineas.isEmpty(), "El pedido debe incluir al menos un artículo");
        Cliente cliente = clienteService.obtener(pedido.getClienteId());
        Reglas.exigir(cliente.isActivo(), "El cliente está dado de baja");

        // Primero se calcula y valida todo; solo después se guarda.
        List<DetallePedido> actuales = pedidoDao.detalles(pedidoId);
        Map<Long, DetallePedido> nuevos = new LinkedHashMap<>();
        for (Solicitud.Linea linea : lineas) {
            DetallePedido nuevo = calcularDetalle(pedido, linea, actuales);
            Reglas.exigir(nuevos.putIfAbsent(nuevo.getArticuloId(), nuevo) == null,
                    "El artículo " + nuevo.getCodigo() + " está repetido");
        }
        for (DetallePedido actual : actuales) {
            Reglas.exigir(nuevos.containsKey(actual.getArticuloId()) || calcularCantidadEntregada(actual) == 0,
                    "El artículo " + actual.getCodigo() + " ya tiene entregas; no puede quitarse del pedido");
        }
        BigDecimal subtotal = nuevos.values().stream().map(DetallePedido::getImporte)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal iva = Dinero.iva(subtotal);
        BigDecimal total = subtotal.add(iva);
        validarLimiteCredito(cliente, pedido.getDiasCredito(), total);

        guardarDetalles(actuales, nuevos);
        pedidoDao.actualizarImportes(pedidoId, subtotal, iva, total);
        if (nuevos.values().stream().allMatch(detalle -> detalle.getCantidadPendiente() == 0)) {
            pedidoDao.actualizarEstado(pedidoId, EstadoPedido.ENTREGADO);
        }
        return obtener(pedidoId);
    }

    /** Entrega lo que haya en existencias; lo que falte queda pendiente. El pedido pasa a ENTREGADO al completarse. */
    public Resultado entregar(long pedidoId) {
        Pedido pedido = obtenerPedidoConBloqueo(pedidoId);
        Reglas.exigir(pedido.getEstado() == EstadoPedido.PENDIENTE, "Solo se entregan pedidos pendientes");
        int surtidoTotal = 0;
        for (DetallePedido d : pedidoDao.detalles(pedidoId)) {
            if (d.getCantidadPendiente() == 0) {
                continue;
            }
            int disponibles = inventario.buscarPorId(d.getArticuloId()).map(ArticuloRef::existencias).orElse(0);
            int surtir = Math.min(d.getCantidadPendiente(), disponibles);
            if (surtir > 0) {
                inventario.descontar(d.getArticuloId(), surtir);
                pedidoDao.actualizarPendiente(d.getDetallePedidoId(), d.getCantidadPendiente() - surtir);
                surtidoTotal += surtir;
            }
        }
        Reglas.exigir(surtidoTotal > 0, "No hay existencias para surtir ningún artículo pendiente del pedido");
        boolean completo = pedidoDao.detalles(pedidoId).stream().allMatch(d -> d.getCantidadPendiente() == 0);
        if (completo) {
            pedidoDao.actualizarEstado(pedidoId, EstadoPedido.ENTREGADO);
        }
        return obtener(pedidoId);
    }

    /** Solo se cancela un pedido pendiente al que no se le ha entregado nada. */
    public Pedido cancelar(long pedidoId) {
        Pedido pedido = obtenerPedidoConBloqueo(pedidoId);
        Reglas.exigir(pedido.getEstado() == EstadoPedido.PENDIENTE, "Solo se cancelan pedidos pendientes");
        boolean sinEntregas = pedidoDao.detalles(pedidoId).stream()
                .allMatch(d -> d.getCantidadPendiente() == d.getCantidadPedida());
        Reglas.exigir(sinEntregas, "El pedido ya tiene entregas parciales; no puede cancelarse");
        pedidoDao.actualizarEstado(pedidoId, EstadoPedido.CANCELADO);
        return obtenerPedido(pedidoId);
    }

    public Resultado obtener(long pedidoId) {
        return new Resultado(obtenerPedido(pedidoId), pedidoDao.detalles(pedidoId));
    }

    /**
     * Lista todos los pedidos históricos, en cualquier estado, ordenados por fecha del pedido (V-37).
     *
     * @param sentido sentido del orden cronológico.
     * @return resumen de cada pedido.
     * @throws mx.unam.fca.scvi.ventas.common.NoEncontradoException si no hay pedidos registrados.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Transactional(readOnly = true)
    public List<ResumenPedido> listar(SentidoOrden sentido) {
        return Reglas.conDatos(pedidoDao.listar(sentido));
    }

    private Pedido obtenerPedido(long pedidoId) {
        return Reglas.encontrado(pedidoDao.getPedido(pedidoId), "Pedido " + pedidoId + " no encontrado");
    }

    /**
     * Obtiene un pedido que se va a modificar, bloqueado frente a otras operaciones simultáneas.
     *
     * @param pedidoId identificador del pedido.
     * @return pedido bloqueado hasta el fin de la transacción.
     * @throws mx.unam.fca.scvi.ventas.common.NoEncontradoException si el pedido no existe.
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private Pedido obtenerPedidoConBloqueo(long pedidoId) {
        return Reglas.encontrado(pedidoDao.obtenerPedidoConBloqueo(pedidoId),
                "Pedido " + pedidoId + " no encontrado");
    }

    /**
     * Calcula, sin guardarla, la línea que resulta de aplicar una solicitud a las líneas actuales del pedido.
     * Si el artículo estaba en varias líneas, se juntan en la primera con la suma de lo entregado.
     * Las existencias solo se validan al agregar un artículo o aumentar su cantidad.
     *
     * @param pedido   pedido al que pertenece la línea.
     * @param linea    artículo y cantidad total solicitados.
     * @param actuales líneas actuales del pedido.
     * @return línea nueva (sin identificador) o copia modificada de la existente.
     * @throws mx.unam.fca.scvi.ventas.common.NoEncontradoException si el artículo no existe o está inactivo.
     * @throws mx.unam.fca.scvi.ventas.common.ReglaNegocioException si la línea es inválida, la cantidad es menor
     *         que la entregada o faltan existencias.
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private DetallePedido calcularDetalle(Pedido pedido, Solicitud.Linea linea, List<DetallePedido> actuales) {
        Reglas.exigir(linea != null && linea.codigo() != null && !linea.codigo().isBlank(),
                "El código del artículo es obligatorio");
        Reglas.exigir(linea.cantidad() > 0, "La cantidad de " + linea.codigo() + " debe ser mayor a cero");
        List<DetallePedido> previos = actuales.stream()
                .filter(detalle -> detalle.getCodigo().equals(linea.codigo())).toList();
        if (previos.isEmpty()) {
            ArticuloRef articulo = buscarArticulo(linea.codigo());
            // MySQL no distingue mayúsculas en el código: el artículo podría estar ya en el pedido.
            previos = actuales.stream()
                    .filter(detalle -> detalle.getArticuloId() == articulo.articuloId()).toList();
            if (previos.isEmpty()) {
                validarExistencias(articulo, linea.cantidad(), linea.promesa(), pedido.getFechaEntrega());
                return new DetallePedido(null, pedido.getPedidoId(), articulo.articuloId(), articulo.codigo(),
                        articulo.nombre(), linea.cantidad(), linea.cantidad(), articulo.precio(),
                        Dinero.importe(articulo.precio(), linea.cantidad()), linea.promesa());
            }
        }
        DetallePedido primero = previos.get(0);
        int cantidadAnterior = previos.stream().mapToInt(DetallePedido::getCantidadPedida).sum();
        int cantidadEntregada = previos.stream().mapToInt(this::calcularCantidadEntregada).sum();
        Reglas.exigir(linea.cantidad() >= cantidadEntregada, "La cantidad de " + primero.getCodigo()
                + " no puede ser menor que la ya entregada (" + cantidadEntregada + ")");
        int cantidadPendiente = linea.cantidad() - cantidadEntregada;
        boolean promesa = linea.promesa() || previos.stream().anyMatch(DetallePedido::isPromesa);
        if (linea.cantidad() > cantidadAnterior) {
            validarExistencias(buscarArticulo(primero.getCodigo()), cantidadPendiente, promesa,
                    pedido.getFechaEntrega());
        }
        return new DetallePedido(primero.getDetallePedidoId(), pedido.getPedidoId(), primero.getArticuloId(),
                primero.getCodigo(), primero.getDescripcion(), linea.cantidad(), cantidadPendiente,
                primero.getPrecio(), Dinero.importe(primero.getPrecio(), linea.cantidad()), promesa);
    }

    /**
     * Guarda en DetallePedido las líneas ya validadas: elimina las sobrantes, actualiza las existentes e inserta
     * las nuevas.
     *
     * @param actuales líneas guardadas del pedido.
     * @param nuevos   líneas que debe tener el pedido, por identificador de artículo.
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private void guardarDetalles(List<DetallePedido> actuales, Map<Long, DetallePedido> nuevos) {
        for (DetallePedido actual : actuales) {
            DetallePedido nuevo = nuevos.get(actual.getArticuloId());
            if (nuevo == null || !actual.getDetallePedidoId().equals(nuevo.getDetallePedidoId())) {
                pedidoDao.eliminarDetalle(actual.getDetallePedidoId());
            }
        }
        for (DetallePedido nuevo : nuevos.values()) {
            if (nuevo.getDetallePedidoId() == null) {
                pedidoDao.insertarDetalle(nuevo);
            } else {
                pedidoDao.actualizarDetalle(nuevo);
            }
        }
    }

    /**
     * Calcula cuántas unidades de una línea ya se entregaron.
     *
     * @param detalle línea del pedido.
     * @return cantidad pedida menos cantidad pendiente.
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private int calcularCantidadEntregada(DetallePedido detalle) {
        return detalle.getCantidadPedida() - detalle.getCantidadPendiente();
    }

    /**
     * Busca en Inventario un artículo activo por su código.
     *
     * @param codigo código del artículo.
     * @return artículo con su precio y existencias vigentes.
     * @throws mx.unam.fca.scvi.ventas.common.NoEncontradoException si no existe o está inactivo.
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private ArticuloRef buscarArticulo(String codigo) {
        return Reglas.encontrado(inventario.buscarPorCodigo(codigo), "El artículo " + codigo + " no existe");
    }

    /**
     * Valida que la cantidad por surtir no exceda las existencias, salvo que se prometa su entrega con al menos
     * un día de anticipación.
     *
     * @param articulo     artículo con sus existencias vigentes.
     * @param cantidad     unidades por surtir.
     * @param promesa      indica si se promete entregar lo que falte.
     * @param fechaEntrega fecha de entrega del pedido.
     * @throws mx.unam.fca.scvi.ventas.common.ReglaNegocioException si faltan existencias y la promesa no es válida.
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private void validarExistencias(ArticuloRef articulo, int cantidad, boolean promesa, LocalDate fechaEntrega) {
        Reglas.exigir(cantidad <= articulo.existencias() || (promesa && fechaEntrega.isAfter(LocalDate.now())),
                "La cantidad pedida de " + articulo.codigo() + " excede el inventario ("
                        + articulo.existencias() + " disponibles): solo se permite con una promesa de entrega"
                        + " con al menos un día de anticipación");
    }

    /**
     * Valida que el saldo pendiente del cliente más el pedido no exceda su límite de crédito.
     * No aplica a los pedidos de contado (cero días de crédito).
     *
     * @param cliente     cliente del pedido.
     * @param diasCredito días de crédito del pedido.
     * @param total       importe total del pedido.
     * @throws mx.unam.fca.scvi.ventas.common.ReglaNegocioException si se excede el límite de crédito.
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private void validarLimiteCredito(Cliente cliente, int diasCredito, BigDecimal total) {
        if (diasCredito > 0) {
            BigDecimal saldo = cuentaDao.saldoPendienteCliente(cliente.getClienteId());
            Reglas.exigir(saldo.add(total).compareTo(cliente.getLimiteCredito()) <= 0,
                    "Excede el límite de crédito del cliente: límite " + cliente.getLimiteCredito()
                            + ", saldo pendiente " + saldo + ", pedido " + total);
        }
    }
}
