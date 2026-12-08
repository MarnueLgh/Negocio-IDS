package mx.unam.fca.scvi.ventas.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import mx.unam.fca.scvi.ventas.common.NoEncontradoException;
import mx.unam.fca.scvi.ventas.common.ReglaNegocioException;
import mx.unam.fca.scvi.ventas.dao.CuentaPorCobrarDao;
import mx.unam.fca.scvi.ventas.dao.PedidoDao;
import mx.unam.fca.scvi.ventas.integracion.ArticuloRef;
import mx.unam.fca.scvi.ventas.integracion.InventarioGateway;
import mx.unam.fca.scvi.ventas.model.Cliente;
import mx.unam.fca.scvi.ventas.model.DetallePedido;
import mx.unam.fca.scvi.ventas.model.EstadoPedido;
import mx.unam.fca.scvi.ventas.model.Pedido;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Pruebas unitarias de PedidoService para V-34 (modificar pedido), con sus dependencias simuladas.
 * El pedido de referencia tiene 5 unidades de A a 100.00, con 2 ya entregadas, y 1 de B a 50.00.
 *
 * Subsistema: Ventas.
 *
 * @author González Cruz Daniel Equipo 3
 *
 * Fecha creación: 08-12-2026
 *
 * Fecha modificación: 08-12-2026
 */
@ExtendWith(MockitoExtension.class)
class PedidoServiceUnitarioTest {

    private static final long PEDIDO_ID = 9L;
    private static final long CLIENTE_ID = 7L;

    @Mock
    private PedidoDao pedidoDao;
    @Mock
    private CuentaPorCobrarDao cuentaDao;
    @Mock
    private InventarioGateway inventario;
    @Mock
    private ClienteService clienteService;
    @Mock
    private EmpleadoService empleadoService;
    @InjectMocks
    private PedidoService pedidoService;

    private Pedido pedido;
    private Cliente cliente;

    /**
     * Prepara el pedido, su cliente y los artículos de inventario (A subió de precio a 120.00).
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @BeforeEach
    void prepararPedido() {
        pedido = new Pedido(PEDIDO_ID, LocalDate.now(), LocalDate.now().plusDays(2), CLIENTE_ID, 4L, 30,
                new BigDecimal("550.00"), new BigDecimal("88.00"), new BigDecimal("638.00"), EstadoPedido.PENDIENTE);
        cliente = new Cliente(CLIENTE_ID, "Cliente", "CLI010101AB1", "Calle 1", "5511111111", null, null,
                new BigDecimal("1000.00"), 30, true, 3L);
        lenient().when(pedidoDao.obtenerPedidoConBloqueo(PEDIDO_ID)).thenReturn(Optional.of(pedido));
        lenient().when(pedidoDao.getPedido(PEDIDO_ID)).thenReturn(Optional.of(pedido));
        lenient().when(pedidoDao.detalles(PEDIDO_ID)).thenReturn(List.of(
                crearDetalle(1L, 10L, "A", 5, 3, "100.00"), crearDetalle(2L, 20L, "B", 1, 1, "50.00")));
        lenient().when(clienteService.obtener(CLIENTE_ID)).thenReturn(cliente);
        lenient().when(cuentaDao.saldoPendienteCliente(CLIENTE_ID)).thenReturn(BigDecimal.ZERO);
        prepararArticulo(10L, "A", "120.00", 4);
        prepararArticulo(20L, "B", "50.00", 10);
        prepararArticulo(30L, "C", "10.00", 5);
    }

    /**
     * Simula un artículo activo del inventario.
     *
     * @param articuloId identificador del artículo.
     * @param codigo código del artículo.
     * @param precio precio vigente.
     * @param existencias unidades disponibles.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private void prepararArticulo(long articuloId, String codigo, String precio, int existencias) {
        lenient().when(inventario.buscarPorCodigo(codigo)).thenReturn(Optional.of(
                new ArticuloRef(articuloId, codigo, "Artículo " + codigo, new BigDecimal(precio), existencias)));
    }

    /**
     * Crea una línea de pedido cuyo importe corresponde a su precio y cantidad.
     *
     * @param detalleId identificador de la línea, o null si es nueva.
     * @param articuloId identificador del artículo.
     * @param codigo código del artículo.
     * @param pedida cantidad pedida.
     * @param pendiente cantidad por surtir.
     * @param precio precio pactado.
     * @return línea del pedido.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private DetallePedido crearDetalle(Long detalleId, long articuloId, String codigo, int pedida, int pendiente,
                                       String precio) {
        BigDecimal precioPactado = new BigDecimal(precio);
        return new DetallePedido(detalleId, PEDIDO_ID, articuloId, codigo, "Artículo " + codigo, pedida, pendiente,
                precioPactado, precioPactado.multiply(BigDecimal.valueOf(pedida)), false);
    }

    /**
     * Crea una línea solicitada sin promesa de entrega.
     *
     * @param codigo código del artículo.
     * @param cantidad cantidad total solicitada.
     * @return línea solicitada.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private PedidoService.Solicitud.Linea crearLinea(String codigo, int cantidad) {
        return new PedidoService.Solicitud.Linea(codigo, cantidad, false);
    }

    /**
     * Comprueba que se rechaza la modificación con una regla de negocio y que no se guarda nada.
     *
     * @param lineas líneas solicitadas.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private void comprobarRechazo(PedidoService.Solicitud.Linea... lineas) {
        assertThrows(ReglaNegocioException.class,
                () -> pedidoService.actualizarLineas(PEDIDO_ID, Arrays.asList(lineas)));
        comprobarSinCambios();
    }

    /**
     * Comprueba que no se llamó a ninguna operación de escritura.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private void comprobarSinCambios() {
        verify(pedidoDao, never()).insertarDetalle(any());
        verify(pedidoDao, never()).actualizarDetalle(any());
        verify(pedidoDao, never()).eliminarDetalle(anyLong());
        verify(pedidoDao, never()).actualizarImportes(anyLong(), any(), any(), any());
        verify(pedidoDao, never()).actualizarEstado(anyLong(), any());
    }

    /**
     * Cambia una cantidad con el precio pactado, agrega un artículo, quita otro y recalcula los importes.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void actualizaAgregaYQuitaLineasYRecalculaLosImportes() {
        pedidoService.actualizarLineas(PEDIDO_ID, List.of(crearLinea("A", 6), crearLinea("C", 2)));

        verify(pedidoDao).actualizarDetalle(crearDetalle(1L, 10L, "A", 6, 4, "100.00"));
        verify(pedidoDao).insertarDetalle(crearDetalle(null, 30L, "C", 2, 2, "10.00"));
        verify(pedidoDao).eliminarDetalle(2L);
        verify(pedidoDao).actualizarImportes(PEDIDO_ID, new BigDecimal("620.00"), new BigDecimal("99.20"),
                new BigDecimal("719.20"));
        verify(pedidoDao, never()).actualizarEstado(anyLong(), any());
    }

    /**
     * Solo se modifican pedidos pendientes.
     *
     * @param estado estado que no admite cambios.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @ParameterizedTest
    @EnumSource(value = EstadoPedido.class, names = "PENDIENTE", mode = EnumSource.Mode.EXCLUDE)
    void rechazaPedidosQueNoEstanPendientes(EstadoPedido estado) {
        pedido.setEstado(estado);

        comprobarRechazo(crearLinea("A", 5));
    }

    /**
     * El límite de crédito considera el saldo pendiente: se acepta el monto exacto y se rechaza un centavo menos.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void validaElLimiteDeCreditoConElSaldoPendiente() {
        when(cuentaDao.saldoPendienteCliente(CLIENTE_ID)).thenReturn(new BigDecimal("420.00"));
        cliente.setLimiteCredito(new BigDecimal("999.99"));
        comprobarRechazo(crearLinea("A", 5));

        cliente.setLimiteCredito(new BigDecimal("1000.00"));
        pedidoService.actualizarLineas(PEDIDO_ID, List.of(crearLinea("A", 5)));

        verify(pedidoDao).actualizarImportes(PEDIDO_ID, new BigDecimal("500.00"), new BigDecimal("80.00"),
                new BigDecimal("580.00"));
    }

    /**
     * Un pedido de contado no consume crédito, igual que al crearlo.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void noValidaElCreditoDeUnPedidoDeContado() {
        pedido.setDiasCredito(0);
        cliente.setLimiteCredito(BigDecimal.ZERO);

        pedidoService.actualizarLineas(PEDIDO_ID, List.of(crearLinea("A", 5)));

        verify(cuentaDao, never()).saldoPendienteCliente(anyLong());
    }

    /**
     * No se puede bajar de la cantidad entregada ni quitar un artículo con entregas.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void protegeLoYaEntregado() {
        comprobarRechazo(crearLinea("A", 1), crearLinea("B", 1));
        comprobarRechazo(crearLinea("B", 1));
    }

    /**
     * Si solo queda lo ya entregado, el pedido pasa a ENTREGADO para poder facturarse.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void marcaComoEntregadoCuandoNoQuedaNadaPorSurtir() {
        pedidoService.actualizarLineas(PEDIDO_ID, List.of(crearLinea("A", 2)));

        verify(pedidoDao).actualizarEstado(PEDIDO_ID, EstadoPedido.ENTREGADO);
    }

    /**
     * Al aumentar se exigen existencias para lo que falta por surtir, salvo promesa de entrega anticipada.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void validaLasExistenciasAlAumentar() {
        comprobarRechazo(crearLinea("A", 7));
        comprobarRechazo(crearLinea("A", 5), crearLinea("C", 6));

        pedidoService.actualizarLineas(PEDIDO_ID, List.of(new PedidoService.Solicitud.Linea("A", 7, true)));

        DetallePedido esperado = crearDetalle(1L, 10L, "A", 7, 5, "100.00");
        esperado.setPromesa(true);
        verify(pedidoDao).actualizarDetalle(esperado);
    }

    /**
     * Un artículo dado de baja del catálogo se puede conservar o reducir, pero no aumentar.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void permiteReducirUnArticuloInactivoPeroNoAumentarlo() {
        when(inventario.buscarPorCodigo("A")).thenReturn(Optional.empty());
        assertThrows(NoEncontradoException.class,
                () -> pedidoService.actualizarLineas(PEDIDO_ID, List.of(crearLinea("A", 6))));
        comprobarSinCambios();

        pedidoService.actualizarLineas(PEDIDO_ID, List.of(crearLinea("A", 4)));

        verify(pedidoDao).actualizarDetalle(crearDetalle(1L, 10L, "A", 4, 2, "100.00"));
    }

    /**
     * Un código con otras mayúsculas corresponde a la misma línea, y repetir el artículo se rechaza.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void reconoceElMismoArticuloConOtrasMayusculas() {
        when(inventario.buscarPorCodigo("a")).thenReturn(Optional.of(
                new ArticuloRef(10L, "A", "Artículo A", new BigDecimal("120.00"), 4)));
        comprobarRechazo(crearLinea("A", 5), crearLinea("a", 5));

        pedidoService.actualizarLineas(PEDIDO_ID, List.of(crearLinea("a", 4)));

        verify(pedidoDao).actualizarDetalle(crearDetalle(1L, 10L, "A", 4, 2, "100.00"));
    }

    /**
     * Las líneas del mismo artículo se juntan en la primera sin perder lo entregado.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void juntaLasLineasDelMismoArticulo() {
        when(pedidoDao.detalles(PEDIDO_ID)).thenReturn(List.of(
                crearDetalle(1L, 10L, "A", 2, 0, "100.00"), crearDetalle(2L, 10L, "A", 3, 2, "100.00")));

        pedidoService.actualizarLineas(PEDIDO_ID, List.of(crearLinea("A", 4)));

        verify(pedidoDao).actualizarDetalle(crearDetalle(1L, 10L, "A", 4, 1, "100.00"));
        verify(pedidoDao).eliminarDetalle(2L);
    }

    /**
     * La cantidad debe ser mayor que cero.
     *
     * @param cantidad cantidad inválida.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void rechazaCantidadesInvalidas(int cantidad) {
        comprobarRechazo(crearLinea("A", 5), crearLinea("B", cantidad));
    }

    /**
     * Se rechazan la lista vacía o ausente, las líneas nulas y las que no tienen código.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void rechazaLineasVacias() {
        comprobarRechazo();
        comprobarRechazo((PedidoService.Solicitud.Linea) null);
        comprobarRechazo(crearLinea(" ", 1));
        assertThrows(ReglaNegocioException.class, () -> pedidoService.actualizarLineas(PEDIDO_ID, null));
    }

    /**
     * No se modifica el pedido de un cliente dado de baja.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void rechazaUnClienteDadoDeBaja() {
        cliente.setActivo(false);

        comprobarRechazo(crearLinea("A", 5));
    }

    /**
     * Un pedido inexistente avisa que no se encontró.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void rechazaUnPedidoInexistente() {
        assertThrows(NoEncontradoException.class,
                () -> pedidoService.actualizarLineas(99L, List.of(crearLinea("A", 5))));
    }
}
