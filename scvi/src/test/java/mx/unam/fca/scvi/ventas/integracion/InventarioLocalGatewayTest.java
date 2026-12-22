package mx.unam.fca.scvi.ventas.integracion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import mx.unam.fca.scvi.inventario.aplicacion.ArticuloServicio;
import mx.unam.fca.scvi.inventario.aplicacion.InventarioAPI;
import mx.unam.fca.scvi.inventario.aplicacion.dto.ArticuloRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.ArticuloNoEncontradoExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.ExistenciasInsuficientesExcepcion;
import mx.unam.fca.scvi.ventas.common.NoEncontradoException;
import mx.unam.fca.scvi.ventas.common.ReglaNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Pruebas unitarias de InventarioLocalGateway, la clase de Ventas que llama a Inventario. Se simulan
 * InventarioAPI, ArticuloServicio y JdbcTemplate con Mockito y se revisa la traducción de excepciones.
 *
 * Subsistema: Ventas.
 *
 * @author Álvarez Aguilar Saúl Antonio Equipo 2
 * @author Pérez Flores Roberto Carlos Equipo 2
 * @author Pérez Muñoz Diego Equipo 2
 *
 * Fecha creación: 17-12-2026
 *
 * Fecha modificación: 17-12-2026
 *
 * Contacto en caso de fallos: Diego_prmz
 */
@ExtendWith(MockitoExtension.class)
class InventarioLocalGatewayTest {

    @Mock
    private ArticuloServicio articuloServicio;

    @Mock
    private InventarioAPI inventarioApi;

    @Mock
    private JdbcTemplate jdbc;

    @InjectMocks
    private InventarioLocalGateway gateway;

    private ArticuloRespuestaDto articulo(long id, String codigo, boolean activo) {
        return ArticuloRespuestaDto.builder().articuloId(id).codigoBarras(codigo).nombre("Taladro")
                .precio(100.5).existencias(50).activo(activo).build();
    }

    @Test
    void buscarPorCodigo_articuloActivo_regresaPrecioComoImporte() {
        when(articuloServicio.listarArticulos()).thenReturn(List.of(articulo(1L, "ART-001", true)));

        ArticuloRef encontrado = gateway.buscarPorCodigo("ART-001").orElseThrow();

        assertEquals(1L, encontrado.articuloId());
        assertEquals(new BigDecimal("100.5"), encontrado.precio());
        assertEquals(50, encontrado.existencias());
    }

    @Test
    void buscarPorCodigo_articuloInactivo_noSeVende() {
        when(articuloServicio.listarArticulos()).thenReturn(List.of(articulo(1L, "ART-001", false)));

        assertTrue(gateway.buscarPorCodigo("ART-001").isEmpty());
    }

    @Test
    void buscarPorId_articuloInexistente_regresaVacio() {
        when(articuloServicio.obtenerArticulo(99L)).thenThrow(new ArticuloNoEncontradoExcepcion("No existe"));

        assertEquals(Optional.empty(), gateway.buscarPorId(99L));
    }

    @Test
    void descontar_cantidadValida_usaInventarioAPI() {
        when(inventarioApi.descontarExistencias(1L, 2)).thenReturn(48);

        gateway.descontar(1L, 2);

        verify(inventarioApi).descontarExistencias(1L, 2);
        verifyNoInteractions(jdbc);
    }

    @Test
    void descontar_existenciasInsuficientes_traduceAReglaNegocio() {
        when(inventarioApi.descontarExistencias(1L, 60))
                .thenThrow(new ExistenciasInsuficientesExcepcion("Solo hay 50"));

        assertThrows(ReglaNegocioException.class, () -> gateway.descontar(1L, 60));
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
    void reponer_cantidadCero_lanzaReglaNegocioSinTocarLaBase() {
        assertThrows(ReglaNegocioException.class, () -> gateway.reponer(1L, 0));
        verifyNoInteractions(jdbc);
    }
}
