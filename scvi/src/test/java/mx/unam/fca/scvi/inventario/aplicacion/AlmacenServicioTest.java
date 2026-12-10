package mx.unam.fca.scvi.inventario.aplicacion;

import mx.unam.fca.scvi.inventario.aplicacion.dto.AlmacenRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.AlmacenSolicitudDto;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.AlmacenDuplicadoExcepcion;
import mx.unam.fca.scvi.inventario.dominio.Almacen;
import mx.unam.fca.scvi.inventario.infraestructura.IAlmacenRepositorio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias del registro de almacenes de distribución (INV-02).
 * Se basan en las pruebas originales de la rama INV-02-RegistrarAlmacen,
 * adaptadas a los DTO y excepciones del subsistema.
 *
 * @author González Cruz Daniel Equipo 3
 * @author Islas López Isis Jezabel Equipo 1
 * @author González Saucedo Oscar Equipo 1
 *
 * Fecha creación: 09-11-2026
 * Fecha modificación: 10-12-2026
 */
@ExtendWith(MockitoExtension.class)
class AlmacenServicioTest {

    @Mock
    private IAlmacenRepositorio almacenRepositorio;

    @InjectMocks
    private AlmacenServicio almacenServicio;

    private Almacen almacen(Long id, String nombre) {
        Almacen almacen = new Almacen();
        almacen.setAlmacenId(id);
        almacen.setNombre(nombre);
        almacen.setDireccion("Av. Universidad 3000");
        almacen.setActivo(true);
        return almacen;
    }

    @Test
    void registrarAlmacen_nombreNuevo_quedaActivo() {
        AlmacenSolicitudDto solicitud = new AlmacenSolicitudDto("Almacén Sur", "Av. Universidad 3000");
        when(almacenRepositorio.existsByNombreIgnoreCase("Almacén Sur")).thenReturn(false);
        when(almacenRepositorio.save(any(Almacen.class))).thenReturn(almacen(1L, "Almacén Sur"));

        AlmacenRespuestaDto resultado = almacenServicio.registrarAlmacen(solicitud);

        assertEquals(1L, resultado.getAlmacenId());
        assertTrue(resultado.getActivo());
    }

    @Test
    void registrarAlmacen_nombreDuplicado_lanzaAlmacenDuplicado() {
        when(almacenRepositorio.existsByNombreIgnoreCase("Almacén Sur")).thenReturn(true);

        assertThrows(AlmacenDuplicadoExcepcion.class, () -> almacenServicio.registrarAlmacen(
                new AlmacenSolicitudDto("Almacén Sur", "Av. Universidad 3000")));
        verify(almacenRepositorio, never()).save(any());
    }

    @Test
    void listarAlmacenes_devuelveTodos() {
        when(almacenRepositorio.findAll()).thenReturn(List.of(almacen(1L, "Norte"), almacen(2L, "Sur")));

        assertEquals(2, almacenServicio.listarAlmacenes().size());
    }
}
