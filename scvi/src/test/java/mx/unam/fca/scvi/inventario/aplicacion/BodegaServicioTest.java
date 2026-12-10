package mx.unam.fca.scvi.inventario.aplicacion;

import mx.unam.fca.scvi.inventario.aplicacion.dto.BodegaRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.BodegaSolicitudDto;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.BodegaDuplicadaExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.BodegaNoEncontradaExcepcion;
import mx.unam.fca.scvi.inventario.dominio.Bodega;
import mx.unam.fca.scvi.inventario.infraestructura.IBodegaRepositorio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias del registro de bodegas (INV-01). Se basan en las pruebas
 * originales de la rama INV-01-RegistrarBodega, adaptadas a los DTO y a las
 * excepciones del subsistema.
 *
 * @author González Cruz Daniel Equipo 3
 * @author Islas López Isis Jezabel Equipo 1
 * @author González Saucedo Oscar Equipo 1
 *
 * Fecha creación: 11-11-2026
 * Fecha modificación: 10-12-2026
 */
@ExtendWith(MockitoExtension.class)
class BodegaServicioTest {

    @Mock
    private IBodegaRepositorio bodegaRepositorio;

    @InjectMocks
    private BodegaServicio bodegaServicio;

    @Test
    void registrarBodega_nombreNuevo_guardaConDescripcion() {
        BodegaSolicitudDto solicitud = new BodegaSolicitudDto(" Bodega Central ", "Principal");
        when(bodegaRepositorio.existsByNombreIgnoreCase("Bodega Central")).thenReturn(false);
        when(bodegaRepositorio.save(any(Bodega.class)))
                .thenReturn(new Bodega(1L, "Bodega Central", "Principal"));

        BodegaRespuestaDto resultado = bodegaServicio.registrarBodega(solicitud);

        assertEquals(1L, resultado.getBodegaId());
        assertEquals("Principal", resultado.getDescripcion());
    }

    @Test
    void registrarBodega_nombreDuplicado_lanzaBodegaDuplicada() {
        when(bodegaRepositorio.existsByNombreIgnoreCase("Bodega Norte")).thenReturn(true);

        assertThrows(BodegaDuplicadaExcepcion.class,
                () -> bodegaServicio.registrarBodega(new BodegaSolicitudDto("Bodega Norte", null)));
        verify(bodegaRepositorio, never()).save(any());
    }

    @Test
    void obtenerBodega_noExiste_lanzaBodegaNoEncontrada() {
        when(bodegaRepositorio.findById(99L)).thenReturn(Optional.empty());

        assertThrows(BodegaNoEncontradaExcepcion.class, () -> bodegaServicio.obtenerBodega(99L));
    }
}
