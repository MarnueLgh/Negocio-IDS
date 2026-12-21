package mx.unam.fca.scvi.compras.aplicacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import mx.unam.fca.scvi.compras.dominio.ArticuloCompra;
import mx.unam.fca.scvi.compras.dominio.RecepcionRef;
import mx.unam.fca.scvi.inventario.aplicacion.ArticuloServicio;
import mx.unam.fca.scvi.inventario.aplicacion.InventarioAPI;
import mx.unam.fca.scvi.inventario.aplicacion.RecepcionServicio;
import mx.unam.fca.scvi.inventario.aplicacion.ReporteServicio;
import mx.unam.fca.scvi.inventario.aplicacion.dto.ArticuloRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.ArticuloSolicitudDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.RecepcionRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.ArticuloNoEncontradoExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.CodigoBarrasDuplicadoExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.ExistenciasInsuficientesExcepcion;
import mx.unam.fca.scvi.inventario.dominio.EstadoMercancia;
import mx.unam.fca.scvi.ventas.common.NoEncontradoException;
import mx.unam.fca.scvi.ventas.common.ReglaNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Pruebas unitarias de InventarioComprasLocalGateway, la única clase de Compras que llama a Inventario.
 * Se simula la interfaz pública de Inventario con Mockito y se revisa la traducción de sus excepciones.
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
class InventarioComprasLocalGatewayTest {

    @Mock
    private ArticuloServicio articuloServicio;

    @Mock
    private RecepcionServicio recepcionServicio;

    @Mock
    private ReporteServicio reporteServicio;

    @Mock
    private InventarioAPI inventarioApi;

    @InjectMocks
    private InventarioComprasLocalGateway gateway;

    private RecepcionRespuestaDto recepcion(long id, EstadoMercancia estado) {
        return RecepcionRespuestaDto.builder().recepcionId(id).articuloId(1L).cantidad(6)
                .fechaRecepcion(LocalDate.now()).estado(estado).build();
    }

    @Test
    void buscarPorId_articuloExistente_convierteElCostoAImporte() {
        when(articuloServicio.obtenerArticulo(1L)).thenReturn(ArticuloRespuestaDto.builder().articuloId(1L)
                .codigoBarras("COM-A").nombre("Martillo").proveedor("Ferretera del Centro").costo(80.5)
                .existencias(2).existenciasMinimas(5).existenciasMaximas(100).activo(true).build());

        ArticuloCompra articulo = gateway.buscarPorId(1L).orElseThrow();

        assertEquals(new BigDecimal("80.5"), articulo.costo());
        assertEquals("COM-A", articulo.codigo());
        assertTrue(articulo.activo());
    }

    @Test
    void buscarPorId_articuloInexistente_regresaVacio() {
        when(articuloServicio.obtenerArticulo(99L)).thenThrow(new ArticuloNoEncontradoExcepcion("No existe"));

        assertEquals(Optional.empty(), gateway.buscarPorId(99L));
    }

    @Test
    void buscarRecepcion_mercanciaDanada_noEstaEnBuenEstado() {
        when(recepcionServicio.listarRecepciones()).thenReturn(List.of(recepcion(77L, EstadoMercancia.DANADO),
                recepcion(78L, EstadoMercancia.BUENO)));

        RecepcionRef danada = gateway.buscarRecepcion(77L).orElseThrow();

        assertFalse(danada.enBuenEstado());
        assertEquals(6, danada.cantidad());
    }

    @Test
    void descontar_existenciasInsuficientes_traduceAReglaNegocio() {
        when(inventarioApi.descontarExistencias(1L, 5)).thenThrow(new ExistenciasInsuficientesExcepcion("Faltan"));

        assertThrows(ReglaNegocioException.class, () -> gateway.descontar(1L, 5));
    }

    @Test
    void descontar_articuloInexistente_traduceANoEncontrado() {
        when(inventarioApi.descontarExistencias(99L, 1)).thenThrow(new ArticuloNoEncontradoExcepcion("No existe"));

        assertThrows(NoEncontradoException.class, () -> gateway.descontar(99L, 1));
    }

    @Test
    void descontar_cantidadCero_lanzaReglaNegocioSinLlamarAInventario() {
        assertThrows(ReglaNegocioException.class, () -> gateway.descontar(1L, 0));
        verifyNoInteractions(inventarioApi);
    }

    @Test
    void registrarArticulo_codigoDeBarrasDuplicado_traduceAReglaNegocio() {
        when(articuloServicio.registrarArticulo(any())).thenThrow(new CodigoBarrasDuplicadoExcepcion("Duplicado"));

        assertThrows(ReglaNegocioException.class, () -> gateway.registrarArticulo(new ArticuloSolicitudDto()));
    }
}
