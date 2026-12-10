package mx.unam.fca.scvi.inventario.aplicacion;

import mx.unam.fca.scvi.inventario.aplicacion.dto.AnaquelRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.AnaquelSolicitudDto;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.AlmacenNoEncontradoExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.AnaquelDuplicadoExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.UbicacionInvalidaExcepcion;
import mx.unam.fca.scvi.inventario.dominio.Anaquel;
import mx.unam.fca.scvi.inventario.dominio.Bodega;
import mx.unam.fca.scvi.inventario.infraestructura.IAlmacenRepositorio;
import mx.unam.fca.scvi.inventario.infraestructura.IAnaquelRepositorio;
import mx.unam.fca.scvi.inventario.infraestructura.IBodegaRepositorio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias del registro de anaqueles (INV-03), una por criterio de
 * aceptación, con estructura Arrange-Act-Assert.
 *
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@ExtendWith(MockitoExtension.class)
class AnaquelServicioTest {

    @Mock
    private IAnaquelRepositorio anaquelRepositorio;

    @Mock
    private IBodegaRepositorio bodegaRepositorio;

    @Mock
    private IAlmacenRepositorio almacenRepositorio;

    private AnaquelServicio anaquelServicio;

    @BeforeEach
    void crearServicio() {
        anaquelServicio = new AnaquelServicio(anaquelRepositorio,
                new UbicacionServicio(bodegaRepositorio, almacenRepositorio));
    }

    @Test
    void registrarAnaquel_enBodegaExistente_quedaAsociadoALaBodega() {
        // Dado que existe la bodega 1
        Bodega bodega = Bodega.builder().bodegaId(1L).nombre("Central").build();
        when(bodegaRepositorio.findById(1L)).thenReturn(Optional.of(bodega));
        when(anaquelRepositorio.save(any(Anaquel.class))).thenAnswer(invocacion -> {
            Anaquel anaquel = invocacion.getArgument(0);
            anaquel.setAnaquelId(10L);
            return anaquel;
        });

        // Cuando registro el pasillo A, estante 3
        AnaquelRespuestaDto resultado = anaquelServicio.registrarAnaquel(new AnaquelSolicitudDto("a", "3", 1L, null));

        // Entonces se guarda en esa bodega
        assertEquals(1L, resultado.getBodegaId());
        assertNull(resultado.getAlmacenId());
        assertEquals("A", resultado.getPasillo());
        assertEquals("Bodega Central", resultado.getUbicacion());
    }

    @Test
    void registrarAnaquel_almacenInexistente_lanzaNoEncontrado() {
        when(almacenRepositorio.findById(99L)).thenReturn(Optional.empty());

        assertThrows(AlmacenNoEncontradoExcepcion.class,
                () -> anaquelServicio.registrarAnaquel(new AnaquelSolicitudDto("A", "3", null, 99L)));
        verify(anaquelRepositorio, never()).save(any());
    }

    @Test
    void registrarAnaquel_sinUbicacionOConAmbas_lanzaUbicacionInvalida() {
        assertThrows(UbicacionInvalidaExcepcion.class,
                () -> anaquelServicio.registrarAnaquel(new AnaquelSolicitudDto("A", "3", null, null)));
        assertThrows(UbicacionInvalidaExcepcion.class,
                () -> anaquelServicio.registrarAnaquel(new AnaquelSolicitudDto("A", "3", 1L, 2L)));
    }

    @Test
    void registrarAnaquel_pasilloYEstanteRepetidos_lanzaDuplicado() {
        when(bodegaRepositorio.findById(1L)).thenReturn(Optional.of(Bodega.builder().bodegaId(1L).nombre("Central").build()));
        when(anaquelRepositorio.existsByBodegaBodegaIdAndPasilloIgnoreCaseAndEstanteIgnoreCase(1L, "A", "3"))
                .thenReturn(true);

        assertThrows(AnaquelDuplicadoExcepcion.class,
                () -> anaquelServicio.registrarAnaquel(new AnaquelSolicitudDto("A", "3", 1L, null)));
    }
}
