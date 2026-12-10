package mx.unam.fca.scvi.inventario.aplicacion;

import mx.unam.fca.scvi.inventario.aplicacion.excepcion.ArticuloNoEncontradoExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.ExistenciasInsuficientesExcepcion;
import mx.unam.fca.scvi.inventario.dominio.Articulo;
import mx.unam.fca.scvi.inventario.dominio.ExistenciaBajoMinimoEvento;
import mx.unam.fca.scvi.inventario.infraestructura.IArticuloRepositorio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias de InventarioFachada, la entrada pública que usan otros
 * subsistemas. Se simula el repositorio y el publicador de eventos con Mockito.
 *
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@ExtendWith(MockitoExtension.class)
class InventarioFachadaTest {

    @Mock
    private IArticuloRepositorio articuloRepositorio;

    @Mock
    private ApplicationEventPublisher publicadorEventos;

    @Mock
    private UbicacionServicio ubicacionServicio;

    @Mock
    private ExistenciaUbicacionServicio existenciaUbicacionServicio;

    @InjectMocks
    private InventarioFachada inventario;

    private Articulo articulo(int existencias, int minimas) {
        return Articulo.builder().articuloId(1L).nombre("Fertilizante 20kg")
                .existencias(existencias).existenciasMinimas(minimas).build();
    }

    @Test
    void descontarExistencias_haySuficientes_devuelveRestantesSinAlerta() {
        // Dado un artículo con 20 existencias y mínimo 5
        when(articuloRepositorio.findById(1L)).thenReturn(Optional.of(articulo(20, 5)));
        when(articuloRepositorio.descontarExistencias(1L, 3)).thenReturn(1);

        // Cuando otro subsistema descuenta 3
        int restantes = inventario.descontarExistencias(1L, 3);

        // Entonces quedan 17 y no se publica alerta
        assertEquals(17, restantes);
        verify(publicadorEventos, never()).publishEvent(any(ExistenciaBajoMinimoEvento.class));
    }

    @Test
    void descontarExistencias_masDeLasQueHay_lanzaExistenciasInsuficientes() {
        when(articuloRepositorio.findById(1L)).thenReturn(Optional.of(articulo(2, 1)));
        when(articuloRepositorio.descontarExistencias(1L, 5)).thenReturn(0);

        assertThrows(ExistenciasInsuficientesExcepcion.class, () -> inventario.descontarExistencias(1L, 5));
    }

    @Test
    void descontarExistencias_quedaEnElMinimo_publicaEventoBajoStock() {
        when(articuloRepositorio.findById(1L)).thenReturn(Optional.of(articulo(8, 5)));
        when(articuloRepositorio.descontarExistencias(1L, 3)).thenReturn(1);

        inventario.descontarExistencias(1L, 3);

        verify(publicadorEventos).publishEvent(any(ExistenciaBajoMinimoEvento.class));
    }

    @Test
    void consultarExistencias_articuloInexistente_lanzaArticuloNoEncontrado() {
        when(articuloRepositorio.findById(9L)).thenReturn(Optional.empty());

        assertThrows(ArticuloNoEncontradoExcepcion.class, () -> inventario.consultarExistencias(9L));
    }
}
