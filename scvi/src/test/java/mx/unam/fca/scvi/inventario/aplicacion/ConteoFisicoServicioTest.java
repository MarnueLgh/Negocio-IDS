package mx.unam.fca.scvi.inventario.aplicacion;

import mx.unam.fca.scvi.inventario.aplicacion.dto.ConteoFisicoRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.ConteoFisicoSolicitudDto;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.ArticuloNoEncontradoExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.ConteoFisicoNoEncontradoExcepcion;
import mx.unam.fca.scvi.inventario.dominio.Articulo;
import mx.unam.fca.scvi.inventario.dominio.Bodega;
import mx.unam.fca.scvi.inventario.dominio.ConteoFisico;
import mx.unam.fca.scvi.inventario.dominio.Ubicacion;
import mx.unam.fca.scvi.inventario.infraestructura.IConteoFisicoRepositorio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias del inventario físico (INV-10), una por criterio de
 * aceptación, con estructura Arrange-Act-Assert.
 *
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@ExtendWith(MockitoExtension.class)
class ConteoFisicoServicioTest {

    @Mock
    private IConteoFisicoRepositorio conteoRepositorio;

    @Mock
    private ArticuloServicio articuloServicio;

    @Mock
    private UbicacionServicio ubicacionServicio;

    @Mock
    private ExistenciaUbicacionServicio existenciaUbicacionServicio;

    @InjectMocks
    private ConteoFisicoServicio conteoFisicoServicio;

    private final Bodega bodega = Bodega.builder().bodegaId(1L).nombre("Central").build();

    private ConteoFisicoSolicitudDto solicitud(int contado) {
        return ConteoFisicoSolicitudDto.builder().articuloId(5L).bodegaId(1L).cantidadContada(contado)
                .encargado("Oscar González").fechaConteo(LocalDate.of(2026, 12, 9)).build();
    }

    private void prepararArticuloConSistema(int enSistema) {
        Articulo articulo = Articulo.builder().articuloId(5L).nombre("Arroz").build();
        Ubicacion ubicacion = new Ubicacion(bodega, null);
        when(articuloServicio.obtenerEntidadArticulo(5L)).thenReturn(articulo);
        when(ubicacionServicio.resolver(1L, null)).thenReturn(ubicacion);
        when(existenciaUbicacionServicio.consultar(5L, ubicacion)).thenReturn(enSistema);
        when(conteoRepositorio.save(any(ConteoFisico.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
    }

    @Test
    void conteoMenorAlSistema_muestraDiferenciaNegativa() {
        // Dado un artículo con 10 existencias en el sistema
        prepararArticuloConSistema(10);

        // Cuando capturo un conteo de 8
        ConteoFisicoRespuestaDto resultado = conteoFisicoServicio.registrarConteo(solicitud(8));

        // Entonces la diferencia es -2
        assertEquals(10, resultado.getCantidadSistema());
        assertEquals(8, resultado.getCantidadContada());
        assertEquals(-2, resultado.getDiferencia());
    }

    @Test
    void conteoCapturado_guardaFechaEncargadoYUbicacion() {
        prepararArticuloConSistema(4);

        ConteoFisicoRespuestaDto resultado = conteoFisicoServicio.registrarConteo(solicitud(4));

        assertEquals("Oscar González", resultado.getEncargado());
        assertEquals(LocalDate.of(2026, 12, 9), resultado.getFechaConteo());
        assertEquals("Bodega Central", resultado.getUbicacion());
        assertEquals(0, resultado.getDiferencia());
    }

    @Test
    void articuloInexistente_lanzaNoEncontrado() {
        when(articuloServicio.obtenerEntidadArticulo(5L)).thenThrow(new ArticuloNoEncontradoExcepcion("No existe"));

        assertThrows(ArticuloNoEncontradoExcepcion.class, () -> conteoFisicoServicio.registrarConteo(solicitud(3)));
        verify(conteoRepositorio, never()).save(any());
    }

    @Test
    void obtenerConteo_inexistente_lanzaNoEncontrado() {
        when(conteoRepositorio.findById(77L)).thenReturn(Optional.empty());

        assertThrows(ConteoFisicoNoEncontradoExcepcion.class, () -> conteoFisicoServicio.obtenerConteo(77L));
    }
}
