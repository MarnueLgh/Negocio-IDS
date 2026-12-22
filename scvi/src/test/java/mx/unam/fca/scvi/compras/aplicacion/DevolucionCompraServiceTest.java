package mx.unam.fca.scvi.compras.aplicacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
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
import mx.unam.fca.scvi.compras.dominio.EstadoCompra;
import mx.unam.fca.scvi.compras.infraestructura.CompraDao;
import mx.unam.fca.scvi.compras.infraestructura.DevolucionCompraDao;
import mx.unam.fca.scvi.ventas.common.NoEncontradoException;
import mx.unam.fca.scvi.ventas.common.ReglaNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Pruebas unitarias de DevolucionCompraService (COM-20). Se simulan los DAO, el servicio de cuentas por
 * pagar y la conexión con Inventario con Mockito.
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
class DevolucionCompraServiceTest {

    @Mock
    private DevolucionCompraDao devolucionDao;

    @Mock
    private CompraDao compraDao;

    @Mock
    private CuentaPorPagarService cuentaService;

    @Mock
    private InventarioComprasGateway inventario;

    @InjectMocks
    private DevolucionCompraService devolucionService;

    private Compra compra(EstadoCompra estado) {
        LocalDate hoy = LocalDate.now();
        return new Compra(20L, 10L, 1L, "F-1", hoy, hoy, hoy, new BigDecimal("570.00"), estado, 7L,
                null, null, null);
    }

    private DetalleCompra comprado(int cantidad, String importe) {
        return new DetalleCompra(1L, 20L, 1L, "COM-A", "Martillo", cantidad, new BigDecimal("100.00"),
                BigDecimal.ZERO, new BigDecimal(importe));
    }

    private DevolucionCompraService.Solicitud solicitud(long articuloId, int cantidad) {
        return new DevolucionCompraService.Solicitud(7L, "Defecto de fábrica",
                List.of(new DevolucionCompraService.Solicitud.Linea(articuloId, cantidad)));
    }

    @Test
    void registrar_devolucionParcial_bajaExistenciasYAplicaElImporte() {
        // Dada una compra de 6 martillos por $570
        when(compraDao.getCompraParaActualizar(20L)).thenReturn(Optional.of(compra(EstadoCompra.REGISTRADA)));
        when(compraDao.detalles(20L)).thenReturn(List.of(comprado(6, "570.00")));
        when(cuentaService.aplicarDevolucion(20L, new BigDecimal("190.00"), 7L, "Defecto de fábrica"))
                .thenReturn(BigDecimal.ZERO);

        // Cuando se devuelven 2
        DevolucionCompraService.Resultado resultado = devolucionService.registrar(20L, solicitud(1L, 2));

        // Entonces se devuelve 2/6 del importe y Inventario baja 2 unidades
        assertEquals(new BigDecimal("190.00"), resultado.devolucion().getTotal());
        assertEquals(new BigDecimal("95.00"), resultado.detalles().get(0).getCostoUnitario());
        verify(inventario).descontar(1L, 2);
        verify(devolucionDao).insertarDevolucion(any());
    }

    @Test
    void registrar_guardaLaDevolucionAntesDeDescontarInventario() {
        when(compraDao.getCompraParaActualizar(20L)).thenReturn(Optional.of(compra(EstadoCompra.REGISTRADA)));
        when(compraDao.detalles(20L)).thenReturn(List.of(comprado(6, "570.00")));
        when(cuentaService.aplicarDevolucion(20L, new BigDecimal("190.00"), 7L, "Defecto de fábrica"))
                .thenReturn(BigDecimal.ZERO);

        devolucionService.registrar(20L, solicitud(1L, 2));

        InOrder orden = inOrder(devolucionDao, inventario);
        orden.verify(devolucionDao).insertarDetalle(any());
        orden.verify(inventario).descontar(1L, 2);
    }

    @Test
    void registrar_ultimaUnidad_absorbeElRedondeo() {
        // Caso límite: 3 piezas por $100; ya se devolvieron 2 por $66.66
        when(compraDao.getCompraParaActualizar(20L)).thenReturn(Optional.of(compra(EstadoCompra.REGISTRADA)));
        when(compraDao.detalles(20L)).thenReturn(List.of(comprado(3, "100.00")));
        when(devolucionDao.detallesPorCompra(20L)).thenReturn(List.of(
                new DetalleDevolucionCompra(1L, 1L, 1L, 2, new BigDecimal("33.33"), new BigDecimal("66.66"))));
        when(cuentaService.aplicarDevolucion(20L, new BigDecimal("33.34"), 7L, "Defecto de fábrica"))
                .thenReturn(new BigDecimal("33.34"));

        DevolucionCompraService.Resultado resultado = devolucionService.registrar(20L, solicitud(1L, 1));

        assertEquals(new BigDecimal("33.34"), resultado.devolucion().getTotal());
        assertEquals(new BigDecimal("33.34"), resultado.devolucion().getSaldoAFavor());
    }

    @Test
    void registrar_masDeLoDisponible_lanzaReglaNegocioSinTocarInventario() {
        when(compraDao.getCompraParaActualizar(20L)).thenReturn(Optional.of(compra(EstadoCompra.REGISTRADA)));
        when(compraDao.detalles(20L)).thenReturn(List.of(comprado(6, "570.00")));

        assertThrows(ReglaNegocioException.class, () -> devolucionService.registrar(20L, solicitud(1L, 7)));
        verifyNoInteractions(inventario, cuentaService);
    }

    @Test
    void registrar_articuloQueNoEsDeLaCompra_lanzaReglaNegocio() {
        when(compraDao.getCompraParaActualizar(20L)).thenReturn(Optional.of(compra(EstadoCompra.REGISTRADA)));
        when(compraDao.detalles(20L)).thenReturn(List.of(comprado(6, "570.00")));

        assertThrows(ReglaNegocioException.class, () -> devolucionService.registrar(20L, solicitud(2L, 1)));
        verifyNoInteractions(inventario);
    }

    @Test
    void registrar_compraCancelada_lanzaReglaNegocio() {
        when(compraDao.getCompraParaActualizar(20L)).thenReturn(Optional.of(compra(EstadoCompra.CANCELADA)));

        assertThrows(ReglaNegocioException.class, () -> devolucionService.registrar(20L, solicitud(1L, 1)));
        verifyNoInteractions(inventario);
    }

    @Test
    void registrar_compraInexistente_lanzaNoEncontrado() {
        when(compraDao.getCompraParaActualizar(99L)).thenReturn(Optional.empty());

        assertThrows(NoEncontradoException.class, () -> devolucionService.registrar(99L, solicitud(1L, 1)));
    }
}
