package mx.unam.fca.scvi.ventas.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import mx.unam.fca.scvi.ventas.common.ReglaNegocioException;
import mx.unam.fca.scvi.ventas.dao.CorteCajaDao;
import mx.unam.fca.scvi.ventas.dao.PagoDao;
import mx.unam.fca.scvi.ventas.dao.TicketDao;
import mx.unam.fca.scvi.ventas.dao.VentaDao;
import mx.unam.fca.scvi.ventas.integracion.ArticuloRef;
import mx.unam.fca.scvi.ventas.integracion.InventarioGateway;
import mx.unam.fca.scvi.ventas.model.CorteCaja;
import mx.unam.fca.scvi.ventas.model.Empleado;
import mx.unam.fca.scvi.ventas.model.EstadoCorte;
import mx.unam.fca.scvi.ventas.model.EstadoVenta;
import mx.unam.fca.scvi.ventas.model.FormaPago;
import mx.unam.fca.scvi.ventas.model.Ticket;
import mx.unam.fca.scvi.ventas.model.TipoEmpleado;
import mx.unam.fca.scvi.ventas.model.Venta;
import mx.unam.fca.scvi.ventas.model.VentaDetalle;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

/**
 * Pruebas unitarias del surtido parcial de VentaDirectaService (V-07), con sus dependencias simuladas.
 * El artículo A cuesta 100.00 y tiene 3 unidades; el artículo B cuesta 50.00 y está agotado.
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
class VentaDirectaServiceUnitarioTest {

    private static final long CAJERO_ID = 4L;
    private static final long CORTE_ID = 6L;
    private static final long VENTA_ID = 8L;

    @Mock
    private VentaDao ventaDao;
    @Mock
    private PagoDao pagoDao;
    @Mock
    private TicketDao ticketDao;
    @Mock
    private CorteCajaDao corteDao;
    @Mock
    private InventarioGateway inventario;
    @Mock
    private EmpleadoService empleadoService;
    @Mock
    private ClienteService clienteService;
    @Mock
    private ComisionService comisionService;
    @Mock
    private TicketService ticketService;
    @Mock
    private ApplicationEventPublisher eventos;
    @InjectMocks
    private VentaDirectaService ventaService;

    /**
     * Prepara un cajero con caja abierta y los artículos A y B.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @BeforeEach
    void prepararCaja() {
        CorteCaja corte = new CorteCaja(CORTE_ID, 1, CAJERO_ID, LocalDateTime.now(), null, BigDecimal.ZERO, 0,
                BigDecimal.ZERO, null, null, null, false, EstadoCorte.ABIERTA);
        lenient().when(empleadoService.obtener(TipoEmpleado.CAJERO, CAJERO_ID)).thenReturn(new Empleado(CAJERO_ID,
                "Cajero", "5500000000", "Calle 1", TipoEmpleado.CAJERO, BigDecimal.ONE, true, null));
        lenient().when(corteDao.buscarAbiertoDeCajero(CAJERO_ID)).thenReturn(Optional.of(corte));
        lenient().when(corteDao.buscarPorId(CORTE_ID)).thenReturn(Optional.of(corte));
        lenient().when(inventario.buscarPorCodigo("A")).thenReturn(Optional.of(
                new ArticuloRef(10L, "A", "Artículo A", new BigDecimal("100.00"), 3)));
        lenient().when(inventario.buscarPorCodigo("B")).thenReturn(Optional.of(
                new ArticuloRef(20L, "B", "Artículo B", new BigDecimal("50.00"), 0)));
        lenient().when(ventaDao.insertarVenta(any())).thenAnswer(llamada -> {
            Venta venta = llamada.getArgument(0);
            venta.setVentaId(VENTA_ID);
            return venta;
        });
        lenient().when(pagoDao.insertarPago(any())).thenAnswer(llamada -> llamada.getArgument(0));
        lenient().when(ticketService.generar(any(), any(), any(), any()))
                .thenReturn(new Ticket(1L, VENTA_ID, "T-000008", "Ticket", LocalDateTime.now()));
    }

    /**
     * Registra una venta en efectivo.
     *
     * @param recibido efectivo recibido.
     * @param lineas artículos solicitados.
     * @return venta registrada.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private VentaDirectaService.ResultadoVenta registrarVenta(String recibido,
                                                              VentaDirectaService.Solicitud.Linea... lineas) {
        return ventaService.registrar(new VentaDirectaService.Solicitud(CAJERO_ID, List.of(lineas),
                FormaPago.EFECTIVO, new BigDecimal(recibido), null, false));
    }

    /**
     * Crea una línea solicitada.
     *
     * @param codigo código del artículo.
     * @param cantidad cantidad solicitada.
     * @return línea solicitada.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private VentaDirectaService.Solicitud.Linea crearLinea(String codigo, int cantidad) {
        return new VentaDirectaService.Solicitud.Linea(codigo, cantidad);
    }

    /**
     * Cobra, descuenta y comisiona solo lo surtido; lo faltante y lo agotado quedan pendientes.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void surteYCobraSoloLoDisponible() {
        VentaDirectaService.ResultadoVenta resultado = registrarVenta("348.00", crearLinea("A", 5),
                crearLinea("B", 2));

        assertEquals(List.of(
                new VentaDetalle(null, VENTA_ID, 10L, "A", "Artículo A", 3, 2, new BigDecimal("100.00"),
                        new BigDecimal("300.00")),
                new VentaDetalle(null, VENTA_ID, 20L, "B", "Artículo B", 0, 2, new BigDecimal("50.00"),
                        new BigDecimal("0.00"))), resultado.detalles());
        assertEquals(new BigDecimal("348.00"), resultado.venta().getTotal());
        assertEquals(new BigDecimal("348.00"), resultado.pago().getImporte());
        verify(inventario).descontar(10L, 3);
        verify(inventario, never()).descontar(eq(20L), anyInt());
        verify(comisionService).generarPorVenta(VENTA_ID, CAJERO_ID, new BigDecimal("300.00"));
    }

    /**
     * Con existencias exactas, sumando líneas repetidas, no queda nada pendiente.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void noDejaPendientesConExistenciasExactas() {
        VentaDetalle detalle = registrarVenta("348.00", crearLinea("A", 1), crearLinea("A", 2)).detalles().get(0);

        assertEquals(3, detalle.getCantidad());
        assertEquals(0, detalle.getCantidadPendiente());
    }

    /**
     * Sin existencias de ningún artículo la venta se rechaza y no se guarda.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void rechazaLaVentaSiNoSePuedeSurtirNada() {
        assertThrows(ReglaNegocioException.class, () -> registrarVenta("100.00", crearLinea("B", 1)));

        verify(ventaDao, never()).insertarVenta(any());
        verify(inventario, never()).descontar(anyLong(), anyInt());
    }

    /**
     * Al cancelar solo regresa al inventario lo que se surtió.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void alCancelarReponeSoloLoSurtido() {
        when(ventaDao.getVenta(VENTA_ID)).thenReturn(Optional.of(new Venta(VENTA_ID, LocalDateTime.now(), CAJERO_ID,
                CORTE_ID, null, false, new BigDecimal("300.00"), new BigDecimal("48.00"), new BigDecimal("348.00"),
                EstadoVenta.COMPLETADA)));
        when(ventaDao.detalles(VENTA_ID)).thenReturn(List.of(
                new VentaDetalle(1L, VENTA_ID, 10L, "A", "Artículo A", 3, 2, new BigDecimal("100.00"),
                        new BigDecimal("300.00")),
                new VentaDetalle(2L, VENTA_ID, 20L, "B", "Artículo B", 0, 2, new BigDecimal("50.00"),
                        new BigDecimal("0.00"))));

        ventaService.cancelar(VENTA_ID);

        verify(inventario).reponer(10L, 3);
        verifyNoMoreInteractions(inventario);
    }
}
