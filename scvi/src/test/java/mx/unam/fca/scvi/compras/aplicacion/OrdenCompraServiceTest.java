package mx.unam.fca.scvi.compras.aplicacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import mx.unam.fca.scvi.compras.dominio.ArticuloCompra;
import mx.unam.fca.scvi.compras.dominio.DetalleOrdenCompra;
import mx.unam.fca.scvi.compras.dominio.EstadoOrden;
import mx.unam.fca.scvi.compras.dominio.OrdenCompra;
import mx.unam.fca.scvi.compras.dominio.Proveedor;
import mx.unam.fca.scvi.compras.dominio.RecepcionOrden;
import mx.unam.fca.scvi.compras.dominio.RecepcionRef;
import mx.unam.fca.scvi.compras.dominio.TipoDescuento;
import mx.unam.fca.scvi.compras.infraestructura.CuentaPorPagarDao;
import mx.unam.fca.scvi.compras.infraestructura.OrdenCompraDao;
import mx.unam.fca.scvi.ventas.common.NoEncontradoException;
import mx.unam.fca.scvi.ventas.common.ReglaNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Pruebas unitarias de OrdenCompraService (COM-08 y COM-10 a COM-16). Se simulan los DAO, el servicio de
 * proveedores y la conexión con Inventario con Mockito.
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
class OrdenCompraServiceTest {

    private static final LocalDate HOY = LocalDate.now();

    @Mock
    private OrdenCompraDao ordenDao;

    @Mock
    private CuentaPorPagarDao cuentaDao;

    @Mock
    private ProveedorService proveedorService;

    @Mock
    private InventarioComprasGateway inventario;

    @InjectMocks
    private OrdenCompraService ordenService;

    private Proveedor proveedor() {
        return new Proveedor(1L, "Ferretera del Centro", "Domicilio", "5512345678", "FCE010203AB1", "Ana",
                "BBVA", "0123456789", BigDecimal.ZERO, 0, false, BigDecimal.ZERO, 1, true, null, null);
    }

    private ArticuloCompra martillo(int existencias) {
        return new ArticuloCompra(1L, "COM-A", "Martillo", "Ferretera del Centro", new BigDecimal("80.00"),
                existencias, 5, 100, true);
    }

    private OrdenCompraService.Solicitud.Linea linea(long articuloId, int cantidad, String descuento,
                                                     TipoDescuento tipo) {
        return new OrdenCompraService.Solicitud.Linea(articuloId, cantidad, new BigDecimal("100.00"),
                new BigDecimal(descuento), tipo);
    }

    private OrdenCompraService.Solicitud solicitud(LocalDate fecha, OrdenCompraService.Solicitud.Linea... lineas) {
        return new OrdenCompraService.Solicitud(1L, 7L, fecha, List.of(lineas));
    }

    private OrdenCompra orden(EstadoOrden estado) {
        return new OrdenCompra(10L, HOY, 1L, 7L, new BigDecimal("1000.00"), estado, null, null, null);
    }

    private DetalleOrdenCompra detalle(long ordenId, long articuloId, int cantidad) {
        return new DetalleOrdenCompra(1L, ordenId, articuloId, "COM-A", "Martillo", cantidad,
                new BigDecimal("100.00"), BigDecimal.ZERO, null, new BigDecimal("1000.00"));
    }

    @Test
    void crear_lineaConDescuento_calculaElTotalYGuardaElDetalle() {
        // Dada una orden de 10 martillos a $100 con $50 de descuento por oferta
        when(proveedorService.obtenerActivo(1L)).thenReturn(proveedor());
        when(inventario.buscarPorId(1L)).thenReturn(Optional.of(martillo(2)));
        when(ordenDao.insertarOrden(any())).thenAnswer(i -> {
            OrdenCompra nueva = i.getArgument(0);
            nueva.setOrdenCompraId(10L);
            return nueva;
        });

        // Cuando se crea
        OrdenCompraService.Resultado resultado = ordenService.crear(
                solicitud(HOY, linea(1L, 10, "50.00", TipoDescuento.OFERTA)));

        // Entonces el total es $950 y el detalle queda ligado a la orden
        assertEquals(new BigDecimal("950.00"), resultado.orden().getTotal());
        assertEquals(EstadoOrden.PENDIENTE, resultado.orden().getEstado());
        ArgumentCaptor<DetalleOrdenCompra> detalle = ArgumentCaptor.forClass(DetalleOrdenCompra.class);
        verify(ordenDao).insertarDetalle(detalle.capture());
        assertEquals(10L, detalle.getValue().getOrdenCompraId());
        assertEquals(new BigDecimal("950.00"), detalle.getValue().getImporte());
    }

    @Test
    void crear_justoEnElMaximoContandoOtraOrdenPendiente_seAcepta() {
        // Caso límite: 80 en existencia + 10 en otra orden + 10 nuevos = 100, el máximo
        when(proveedorService.obtenerActivo(1L)).thenReturn(proveedor());
        when(inventario.buscarPorId(1L)).thenReturn(Optional.of(martillo(80)));
        OrdenCompra otra = orden(EstadoOrden.PENDIENTE);
        otra.setOrdenCompraId(3L);
        when(ordenDao.buscar(null, 1L, EstadoOrden.PENDIENTE, null, null)).thenReturn(List.of(otra));
        when(ordenDao.detalles(3L)).thenReturn(List.of(detalle(3L, 1L, 10)));
        when(ordenDao.insertarOrden(any())).thenAnswer(i -> {
            OrdenCompra nueva = i.getArgument(0);
            nueva.setOrdenCompraId(11L);
            return nueva;
        });

        OrdenCompraService.Resultado resultado = ordenService.crear(solicitud(HOY, linea(1L, 10, "0", null)));

        assertEquals(new BigDecimal("1000.00"), resultado.orden().getTotal());
    }

    @Test
    void crear_rebasaElMaximo_lanzaReglaNegocioYNoGuarda() {
        when(proveedorService.obtenerActivo(1L)).thenReturn(proveedor());
        when(inventario.buscarPorId(1L)).thenReturn(Optional.of(martillo(95)));

        assertThrows(ReglaNegocioException.class,
                () -> ordenService.crear(solicitud(HOY, linea(1L, 10, "0", null))));
        verify(ordenDao, never()).insertarOrden(any());
    }

    @Test
    void crear_articuloRepetido_lanzaReglaNegocio() {
        when(proveedorService.obtenerActivo(1L)).thenReturn(proveedor());
        when(inventario.buscarPorId(1L)).thenReturn(Optional.of(martillo(2)));

        assertThrows(ReglaNegocioException.class, () -> ordenService.crear(
                solicitud(HOY, linea(1L, 1, "0", null), linea(1L, 2, "0", null))));
        verify(ordenDao, never()).insertarOrden(any());
    }

    @Test
    void crear_descuentoSinTipo_lanzaReglaNegocio() {
        when(proveedorService.obtenerActivo(1L)).thenReturn(proveedor());
        when(inventario.buscarPorId(1L)).thenReturn(Optional.of(martillo(2)));

        assertThrows(ReglaNegocioException.class,
                () -> ordenService.crear(solicitud(HOY, linea(1L, 10, "50.00", null))));
    }

    @Test
    void crear_fechaFutura_lanzaReglaNegocioSinConsultarAlProveedor() {
        assertThrows(ReglaNegocioException.class,
                () -> ordenService.crear(solicitud(HOY.plusDays(1), linea(1L, 1, "0", null))));
        verify(proveedorService, never()).obtenerActivo(1L);
    }

    @Test
    void crear_articuloInexistente_lanzaNoEncontrado() {
        when(proveedorService.obtenerActivo(1L)).thenReturn(proveedor());
        when(inventario.buscarPorId(1L)).thenReturn(Optional.empty());

        assertThrows(NoEncontradoException.class,
                () -> ordenService.crear(solicitud(HOY, linea(1L, 1, "0", null))));
    }

    @Test
    void cancelar_ordenPendiente_guardaUsuarioMotivoYFecha() {
        OrdenCompra pendiente = orden(EstadoOrden.PENDIENTE);
        when(ordenDao.getOrden(10L)).thenReturn(Optional.of(pendiente));

        ordenService.cancelar(10L, 7L, " Proveedor sin existencias ");

        assertEquals(EstadoOrden.CANCELADA, pendiente.getEstado());
        assertEquals("Proveedor sin existencias", pendiente.getMotivoCancelacion());
        assertEquals(7L, pendiente.getUsuarioCancelacionId());
        verify(ordenDao).guardarCambios();
    }

    @Test
    void cancelar_ordenSurtida_lanzaReglaNegocio() {
        when(ordenDao.getOrden(10L)).thenReturn(Optional.of(orden(EstadoOrden.SURTIDA)));

        assertThrows(ReglaNegocioException.class, () -> ordenService.cancelar(10L, 7L, "Motivo"));
        verify(ordenDao, never()).guardarCambios();
    }

    @Test
    void obtener_ordenInexistente_lanzaNoEncontrado() {
        when(ordenDao.getOrden(99L)).thenReturn(Optional.empty());

        assertThrows(NoEncontradoException.class, () -> ordenService.obtener(99L));
    }

    @Test
    void ligarRecepciones_valida_marcaSurtidaYPermiteRegistrarLaCompra() {
        OrdenCompra pendiente = orden(EstadoOrden.PENDIENTE);
        RecepcionRef recepcion = new RecepcionRef(77L, 1L, 6, HOY, true);
        when(ordenDao.getOrden(10L)).thenReturn(Optional.of(pendiente));
        when(ordenDao.detalles(10L)).thenReturn(List.of(detalle(10L, 1L, 10)));
        when(inventario.buscarRecepcion(77L)).thenReturn(Optional.of(recepcion));
        when(ordenDao.buscarRecepcion(77L)).thenReturn(Optional.empty());
        when(ordenDao.recepciones(10L)).thenReturn(List.of(new RecepcionOrden(1L, 10L, 77L)));

        OrdenCompraService.Verificacion verificacion = ordenService.ligarRecepciones(10L, List.of(77L));

        assertEquals(EstadoOrden.SURTIDA, pendiente.getEstado());
        assertTrue(verificacion.puedeRegistrarCompra());
        assertEquals(4, verificacion.articulos().get(0).diferencia());
    }

    @Test
    void ligarRecepciones_deOtroArticulo_lanzaReglaNegocioYNoLiga() {
        when(ordenDao.getOrden(10L)).thenReturn(Optional.of(orden(EstadoOrden.PENDIENTE)));
        when(ordenDao.detalles(10L)).thenReturn(List.of(detalle(10L, 1L, 10)));
        when(inventario.buscarRecepcion(77L)).thenReturn(Optional.of(new RecepcionRef(77L, 2L, 6, HOY, true)));
        when(ordenDao.buscarRecepcion(77L)).thenReturn(Optional.empty());

        assertThrows(ReglaNegocioException.class, () -> ordenService.ligarRecepciones(10L, List.of(77L)));
        verify(ordenDao, never()).insertarRecepcion(any());
    }

    @Test
    void verificar_sinRecepciones_indicaPendienteDeSurtido() {
        when(ordenDao.getOrden(10L)).thenReturn(Optional.of(orden(EstadoOrden.PENDIENTE)));
        when(ordenDao.detalles(10L)).thenReturn(List.of(detalle(10L, 1L, 10)));

        OrdenCompraService.Verificacion verificacion = ordenService.verificar(10L);

        assertEquals("Pendiente de surtido", verificacion.mensaje());
        assertFalse(verificacion.puedeRegistrarCompra());
    }
}
