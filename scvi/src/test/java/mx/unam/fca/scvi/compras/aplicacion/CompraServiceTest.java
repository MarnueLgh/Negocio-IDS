package mx.unam.fca.scvi.compras.aplicacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import mx.unam.fca.scvi.compras.dominio.Compra;
import mx.unam.fca.scvi.compras.dominio.DetalleCompra;
import mx.unam.fca.scvi.compras.dominio.DetalleDevolucionCompra;
import mx.unam.fca.scvi.compras.dominio.DetalleOrdenCompra;
import mx.unam.fca.scvi.compras.dominio.EstadoCompra;
import mx.unam.fca.scvi.compras.dominio.EstadoOrden;
import mx.unam.fca.scvi.compras.dominio.OrdenCompra;
import mx.unam.fca.scvi.compras.dominio.Proveedor;
import mx.unam.fca.scvi.compras.dominio.RecepcionRef;
import mx.unam.fca.scvi.compras.dominio.TipoDescuento;
import mx.unam.fca.scvi.compras.infraestructura.CompraDao;
import mx.unam.fca.scvi.compras.infraestructura.CuentaPorPagarDao;
import mx.unam.fca.scvi.compras.infraestructura.DevolucionCompraDao;
import mx.unam.fca.scvi.compras.infraestructura.OrdenCompraDao;
import mx.unam.fca.scvi.ventas.common.NoEncontradoException;
import mx.unam.fca.scvi.ventas.common.ReglaNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Pruebas unitarias de CompraService (COM-17 a COM-19 y COM-21 a COM-24). Se simulan los DAO, los otros
 * servicios de Compras y la conexión con Inventario con Mockito.
 *
 * Subsistema: Compras.
 *
 * @author Álvarez Aguilar Saúl Antonio Equipo 2
 * @author Pérez Flores Roberto Carlos Equipo 2
 * @author Pérez Muñoz Diego Equipo 2
 *
 * Fecha creación: 15-12-2026
 *
 * Fecha modificación: 15-12-2026
 *
 * Contacto en caso de fallos: Diego_prmz
 */
@ExtendWith(MockitoExtension.class)
class CompraServiceTest {

    private static final LocalDate HOY = LocalDate.now();

    @Mock
    private CompraDao compraDao;

    @Mock
    private OrdenCompraDao ordenDao;

    @Mock
    private CuentaPorPagarDao cuentaDao;

    @Mock
    private DevolucionCompraDao devolucionDao;

    @Mock
    private OrdenCompraService ordenService;

    @Mock
    private CuentaPorPagarService cuentaService;

    @Mock
    private ProveedorService proveedorService;

    @Mock
    private InventarioComprasGateway inventario;

    @InjectMocks
    private CompraService compraService;

    private Proveedor proveedor() {
        return new Proveedor(1L, "Ferretera del Centro", "Domicilio", "5512345678", "FCE010203AB1", "Ana",
                "BBVA", "0123456789", BigDecimal.ZERO, 30, false, BigDecimal.ZERO, 1, true, null, null);
    }

    private OrdenCompra orden(EstadoOrden estado) {
        return new OrdenCompra(10L, HOY, 1L, 7L, new BigDecimal("950.00"), estado, null, null, null);
    }

    /** 10 martillos a $100 con $50 de descuento por oferta. */
    private DetalleOrdenCompra pedido() {
        return new DetalleOrdenCompra(1L, 10L, 1L, "COM-A", "Martillo", 10, new BigDecimal("100.00"),
                new BigDecimal("50.00"), TipoDescuento.OFERTA, new BigDecimal("950.00"));
    }

    private Compra compra(EstadoCompra estado) {
        return new Compra(20L, 10L, 1L, "F-1", HOY, HOY, HOY, new BigDecimal("570.00"), estado, 7L,
                null, null, null);
    }

    @Test
    void registrar_recepcionParcial_prorrateaElDescuentoYGeneraCuentas() {
        // Dada una orden surtida de la que Inventario recibió 6 de 10 martillos en buen estado
        OrdenCompra surtida = orden(EstadoOrden.SURTIDA);
        when(ordenDao.getOrden(10L)).thenReturn(Optional.of(surtida));
        when(ordenService.recepciones(10L)).thenReturn(List.of(new RecepcionRef(77L, 1L, 6, HOY, true)));
        when(ordenDao.detalles(10L)).thenReturn(List.of(pedido()));
        when(compraDao.buscarPorFactura(1L, "F-1")).thenReturn(Optional.empty());
        when(compraDao.insertarCompra(any())).thenAnswer(i -> {
            Compra nueva = i.getArgument(0);
            nueva.setCompraId(20L);
            return nueva;
        });
        when(compraDao.getCompra(20L)).thenAnswer(i -> Optional.of(compra(EstadoCompra.REGISTRADA)));
        when(proveedorService.obtener(1L)).thenReturn(proveedor());

        // Cuando se registra la compra
        compraService.registrar(new CompraService.Solicitud(10L, " F-1 ", 7L));

        // Entonces el descuento se prorratea (6/10 de $50) y se generan sus cuentas por pagar
        ArgumentCaptor<DetalleCompra> detalle = ArgumentCaptor.forClass(DetalleCompra.class);
        verify(compraDao).insertarDetalle(detalle.capture());
        assertEquals(6, detalle.getValue().getCantidad());
        assertEquals(new BigDecimal("30.00"), detalle.getValue().getDescuento());
        assertEquals(new BigDecimal("570.00"), detalle.getValue().getImporte());
        verify(cuentaService).generar(any(Compra.class), any(Proveedor.class));
        assertEquals(EstadoOrden.COMPRADA, surtida.getEstado());
    }

    @Test
    void registrar_ordenSinRecepcion_lanzaReglaNegocioYNoGuarda() {
        when(ordenDao.getOrden(10L)).thenReturn(Optional.of(orden(EstadoOrden.PENDIENTE)));

        assertThrows(ReglaNegocioException.class,
                () -> compraService.registrar(new CompraService.Solicitud(10L, "F-1", 7L)));
        verify(compraDao, never()).insertarCompra(any());
    }

    @Test
    void registrar_mercanciaDanada_lanzaReglaNegocio() {
        when(ordenDao.getOrden(10L)).thenReturn(Optional.of(orden(EstadoOrden.SURTIDA)));
        when(ordenService.recepciones(10L)).thenReturn(List.of(new RecepcionRef(77L, 1L, 6, HOY, false)));
        when(ordenDao.detalles(10L)).thenReturn(List.of(pedido()));

        assertThrows(ReglaNegocioException.class,
                () -> compraService.registrar(new CompraService.Solicitud(10L, "F-1", 7L)));
        verify(compraDao, never()).insertarCompra(any());
    }

    @Test
    void registrar_facturaRepetidaDelProveedor_lanzaReglaNegocioYNoGuarda() {
        when(ordenDao.getOrden(10L)).thenReturn(Optional.of(orden(EstadoOrden.SURTIDA)));
        when(ordenService.recepciones(10L)).thenReturn(List.of(new RecepcionRef(77L, 1L, 6, HOY, true)));
        when(ordenDao.detalles(10L)).thenReturn(List.of(pedido()));
        when(compraDao.buscarPorFactura(1L, "F-1")).thenReturn(Optional.of(compra(EstadoCompra.REGISTRADA)));

        assertThrows(ReglaNegocioException.class,
                () -> compraService.registrar(new CompraService.Solicitud(10L, "F-1", 7L)));
        verify(compraDao, never()).insertarCompra(any());
        verifyNoInteractions(cuentaService);
    }

    @Test
    void registrar_sinNumeroDeFactura_lanzaReglaNegocioSinConsultarLaOrden() {
        assertThrows(ReglaNegocioException.class,
                () -> compraService.registrar(new CompraService.Solicitud(10L, "  ", 7L)));
        verifyNoInteractions(ordenDao);
    }

    @Test
    void cancelar_conDevolucionPrevia_descuentaSoloLoQueSigueEnExistencias() {
        // Dada una compra de 6 martillos de la que ya se devolvieron 2
        Compra registrada = compra(EstadoCompra.REGISTRADA);
        when(compraDao.getCompraParaActualizar(20L)).thenReturn(Optional.of(registrada));
        when(devolucionDao.detallesPorCompra(20L)).thenReturn(List.of(
                new DetalleDevolucionCompra(1L, 1L, 1L, 2, new BigDecimal("95.00"), new BigDecimal("190.00"))));
        when(compraDao.detalles(20L)).thenReturn(List.of(new DetalleCompra(1L, 20L, 1L, "COM-A", "Martillo", 6,
                new BigDecimal("100.00"), new BigDecimal("30.00"), new BigDecimal("570.00"))));
        when(cuentaService.cancelarPorCompra(20L, 7L, "Error de captura")).thenReturn(new BigDecimal("100.00"));

        // Cuando se cancela
        CompraService.Cancelacion cancelacion = compraService.cancelar(20L, 7L, "Error de captura");

        // Entonces Inventario baja solo 4 y se informa lo pagado por recuperar
        verify(inventario).descontar(1L, 4);
        assertEquals(EstadoCompra.CANCELADA, registrada.getEstado());
        assertEquals(new BigDecimal("100.00"), cancelacion.importePagadoPorRecuperar());
    }

    @Test
    void cancelar_guardaLaCancelacionAntesDeDescontarInventario() {
        // InventarioAPI limpia el contexto de JPA: lo que se cambie después de descontar no se guardaría
        when(compraDao.getCompraParaActualizar(20L)).thenReturn(Optional.of(compra(EstadoCompra.REGISTRADA)));
        when(compraDao.detalles(20L)).thenReturn(List.of(new DetalleCompra(1L, 20L, 1L, "COM-A", "Martillo", 6,
                new BigDecimal("100.00"), BigDecimal.ZERO, new BigDecimal("600.00"))));
        when(cuentaService.cancelarPorCompra(20L, 7L, "Motivo")).thenReturn(BigDecimal.ZERO);

        compraService.cancelar(20L, 7L, "Motivo");

        InOrder orden = inOrder(compraDao, inventario);
        orden.verify(compraDao).guardarCambios();
        orden.verify(inventario).descontar(1L, 6);
    }

    @Test
    void cancelar_compraYaCancelada_lanzaReglaNegocioSinTocarInventario() {
        when(compraDao.getCompraParaActualizar(20L)).thenReturn(Optional.of(compra(EstadoCompra.CANCELADA)));

        assertThrows(ReglaNegocioException.class, () -> compraService.cancelar(20L, 7L, "Motivo"));
        verify(inventario, never()).descontar(anyLong(), anyInt());
    }

    @Test
    void obtener_compraInexistente_lanzaNoEncontrado() {
        when(compraDao.getCompra(99L)).thenReturn(Optional.empty());

        assertThrows(NoEncontradoException.class, () -> compraService.obtener(99L));
    }

    @Test
    void consultar_periodoInvertido_lanzaReglaNegocio() {
        assertThrows(ReglaNegocioException.class, () -> compraService.consultar(HOY, HOY.minusDays(1),
                null, null, null, null));
        verifyNoInteractions(compraDao);
    }
}
