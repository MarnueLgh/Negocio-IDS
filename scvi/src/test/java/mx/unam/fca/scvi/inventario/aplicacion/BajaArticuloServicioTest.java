package mx.unam.fca.scvi.inventario.aplicacion;

import mx.unam.fca.scvi.inventario.aplicacion.dto.ArticuloBajaSolicitudDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.ArticuloRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.ArticuloNoEncontradoExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.ReglaNegocioInventarioExcepcion;
import mx.unam.fca.scvi.inventario.dominio.Articulo;
import mx.unam.fca.scvi.inventario.infraestructura.IArticuloRepositorio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias de la baja lógica de artículos (INV-05).
 * Cada prueba corresponde a un criterio de aceptación (Dado/Cuando/Entonces)
 * y sigue la estructura Arrange-Act-Assert.
 *
 * @author Islas López Isis Jezabel Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@ExtendWith(MockitoExtension.class)
class BajaArticuloServicioTest {

    @Mock
    private IArticuloRepositorio articuloRepositorio;

    @InjectMocks
    private ArticuloServicio articuloServicio;

    private Articulo articulo(boolean activo) {
        Articulo articulo = new Articulo();
        articulo.setArticuloId(1L);
        articulo.setNombre("Arroz");
        articulo.setExistencias(10);
        articulo.setExistenciasMinimas(2);
        articulo.setActivo(activo);
        return articulo;
    }

    @Test
    void darDeBaja_articuloActivo_quedaInactivoConMotivo() {
        // Dado un artículo activo
        when(articuloRepositorio.findById(1L)).thenReturn(Optional.of(articulo(true)));
        when(articuloRepositorio.save(any(Articulo.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

        // Cuando lo doy de baja con un motivo
        ArticuloRespuestaDto resultado = articuloServicio.darDeBajaArticulo(1L,
                new ArticuloBajaSolicitudDto("  Descontinuado por el proveedor "));

        // Entonces queda inactivo y no se borra
        assertFalse(resultado.getActivo());
        verify(articuloRepositorio, never()).delete(any());
        verify(articuloRepositorio).save(any(Articulo.class));
    }

    @Test
    void darDeBaja_guardaMotivoYFecha() {
        Articulo articulo = articulo(true);
        when(articuloRepositorio.findById(1L)).thenReturn(Optional.of(articulo));
        when(articuloRepositorio.save(any(Articulo.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

        articuloServicio.darDeBajaArticulo(1L, new ArticuloBajaSolicitudDto("Caducado"));

        assertEquals("Caducado", articulo.getMotivoBaja());
        assertNotNull(articulo.getFechaBaja());
    }

    @Test
    void darDeBaja_articuloYaInactivo_lanzaReglaNegocio() {
        when(articuloRepositorio.findById(1L)).thenReturn(Optional.of(articulo(false)));

        assertThrows(ReglaNegocioInventarioExcepcion.class,
                () -> articuloServicio.darDeBajaArticulo(1L, new ArticuloBajaSolicitudDto("Otra vez")));
        verify(articuloRepositorio, never()).save(any());
    }

    @Test
    void darDeBaja_articuloInexistente_lanzaNoEncontrado() {
        when(articuloRepositorio.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ArticuloNoEncontradoExcepcion.class,
                () -> articuloServicio.darDeBajaArticulo(99L, new ArticuloBajaSolicitudDto("No existe")));
    }
}
