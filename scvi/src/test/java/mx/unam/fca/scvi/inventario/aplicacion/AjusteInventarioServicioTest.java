package mx.unam.fca.scvi.inventario.aplicacion;

import mx.unam.fca.scvi.inventario.aplicacion.dto.AjusteRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.AjusteSolicitudDto;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.AjusteInvalidoExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.AjusteNoEncontradoExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.ArticuloNoEncontradoExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.BodegaNoEncontradaExcepcion;
import mx.unam.fca.scvi.inventario.dominio.AjusteInventario;
import mx.unam.fca.scvi.inventario.dominio.Articulo;
import mx.unam.fca.scvi.inventario.dominio.Bodega;
import mx.unam.fca.scvi.inventario.dominio.ExistenciaBajoMinimoEvento;
import mx.unam.fca.scvi.inventario.dominio.TipoAjuste;
import mx.unam.fca.scvi.inventario.dominio.TipoArticulo;
import mx.unam.fca.scvi.inventario.infraestructura.IAjusteInventarioRepositorio;
import mx.unam.fca.scvi.inventario.infraestructura.IArticuloRepositorio;
import mx.unam.fca.scvi.inventario.infraestructura.IBodegaRepositorio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias de AjusteInventarioServicio con repositorios y
 * ArticuloServicio simulados mediante Mockito (historia INV-11).
 *
 * @author Islas López Isis Jezabel Equipo 1
 *
 * Fecha creación: 01-12-2026
 *
 * Fecha modificación: 08-12-2026
 */
@ExtendWith(MockitoExtension.class)
class AjusteInventarioServicioTest {

    private static final LocalDate HOY_MEXICO = LocalDate.now(ZoneId.of("America/Mexico_City"));

    @Mock
    private IAjusteInventarioRepositorio ajusteRepositorio;

    @Mock
    private IArticuloRepositorio articuloRepositorio;

    @Mock
    private IBodegaRepositorio bodegaRepositorio;

    @Mock
    private ArticuloServicio articuloServicio;

    @Mock
    private ApplicationEventPublisher publicadorEventos;

    @Mock
    private ExistenciaUbicacionServicio existenciaUbicacionServicio;

    @InjectMocks
    private AjusteInventarioServicio ajusteServicio;

    private Articulo crearArticulo(int existencias, boolean activo) {
        return Articulo.builder()
                .articuloId(1L)
                .nombre("Leche entera")
                .tipo(TipoArticulo.NO_PERECEDERO)
                .existencias(existencias)
                .existenciasMinimas(5)
                .existenciasMaximas(50)
                .activo(activo)
                .build();
    }

    private AjusteSolicitudDto crearSolicitud(TipoAjuste tipo, int cantidad, LocalDate fechaAjuste) {
        return AjusteSolicitudDto.builder()
                .articuloId(1L)
                .bodegaId(1L)
                .tipo(tipo)
                .cantidad(cantidad)
                .fechaAjuste(fechaAjuste)
                .encargado("  Carlos Mendoza  ")
                .motivo("  Diferencia en conteo físico  ")
                .ubicacion("   ")
                .build();
    }

    private void prepararArticuloYBodega(Articulo articulo) {
        when(articuloServicio.obtenerEntidadArticulo(1L)).thenReturn(articulo);
        lenient().when(bodegaRepositorio.findById(1L))
                .thenReturn(Optional.of(Bodega.builder().bodegaId(1L).nombre("Bodega Central").build()));
        lenient().when(ajusteRepositorio.save(any(AjusteInventario.class))).thenAnswer(invocacion -> {
            AjusteInventario ajuste = invocacion.getArgument(0);
            ajuste.setAjusteId(10L);
            return ajuste;
        });
    }

    @Test
    void registrarIncrementoValidoSumaExistenciasYGuardaAuditoria() {
        prepararArticuloYBodega(crearArticulo(10, true));
        when(articuloRepositorio.sumarExistencias(1L, 5)).thenReturn(1);

        AjusteRespuestaDto resultado = ajusteServicio.registrarAjuste(
                crearSolicitud(TipoAjuste.INCREMENTO, 5, HOY_MEXICO));

        assertEquals(10L, resultado.getAjusteId());
        assertEquals(TipoAjuste.INCREMENTO, resultado.getTipo());
        assertEquals(10, resultado.getExistenciasAnteriores());
        assertEquals(15, resultado.getExistenciasPosteriores());
        assertEquals("Carlos Mendoza", resultado.getEncargado());
        assertEquals("Diferencia en conteo físico", resultado.getMotivo());
        assertNull(resultado.getUbicacion());
        assertFalse(resultado.isBajoStock());
        assertFalse(resultado.isExcedeMaximo());

        ArgumentCaptor<AjusteInventario> captor = ArgumentCaptor.forClass(AjusteInventario.class);
        verify(ajusteRepositorio).save(captor.capture());
        assertEquals(15, captor.getValue().getExistenciasPosteriores());
    }

    @Test
    void registrarDecrementoValidoDescuentaExistencias() {
        prepararArticuloYBodega(crearArticulo(10, true));
        when(articuloRepositorio.descontarExistencias(1L, 4)).thenReturn(1);

        AjusteRespuestaDto resultado = ajusteServicio.registrarAjuste(
                crearSolicitud(TipoAjuste.DECREMENTO, 4, HOY_MEXICO));

        assertEquals(10, resultado.getExistenciasAnteriores());
        assertEquals(6, resultado.getExistenciasPosteriores());
        assertFalse(resultado.isBajoStock());
        verify(articuloRepositorio).descontarExistencias(1L, 4);
    }

    @Test
    void registrarDecrementoHastaCeroExactoEsValidoYMarcaBajoStock() {
        prepararArticuloYBodega(crearArticulo(10, true));
        when(articuloRepositorio.descontarExistencias(1L, 10)).thenReturn(1);

        AjusteRespuestaDto resultado = ajusteServicio.registrarAjuste(
                crearSolicitud(TipoAjuste.DECREMENTO, 10, HOY_MEXICO));

        assertEquals(0, resultado.getExistenciasPosteriores());
        assertTrue(resultado.isBajoStock());
        verify(ajusteRepositorio).save(any(AjusteInventario.class));
        verify(publicadorEventos).publishEvent(any(ExistenciaBajoMinimoEvento.class));
    }

    @Test
    void registrarIncrementoQueSuperaMaximoSeGuardaYLoIndica() {
        prepararArticuloYBodega(crearArticulo(10, true));
        when(articuloRepositorio.sumarExistencias(1L, 45)).thenReturn(1);

        AjusteRespuestaDto resultado = ajusteServicio.registrarAjuste(
                crearSolicitud(TipoAjuste.INCREMENTO, 45, HOY_MEXICO));

        assertEquals(55, resultado.getExistenciasPosteriores());
        assertTrue(resultado.isExcedeMaximo());
        verify(ajusteRepositorio).save(any(AjusteInventario.class));
    }

    @Test
    void registrarDecrementoQueDejaExistenciasNegativasLanzaExcepcionSinGuardar() {
        prepararArticuloYBodega(crearArticulo(10, true));

        assertThrows(AjusteInvalidoExcepcion.class, () -> ajusteServicio.registrarAjuste(
                crearSolicitud(TipoAjuste.DECREMENTO, 11, HOY_MEXICO)));

        verify(articuloRepositorio, never()).descontarExistencias(anyLong(), anyInt());
        verify(ajusteRepositorio, never()).save(any());
    }

    @Test
    void registrarDecrementoCuandoDescuentoAtomicoFallaLanzaExcepcionSinGuardar() {
        prepararArticuloYBodega(crearArticulo(10, true));
        when(articuloRepositorio.descontarExistencias(1L, 5)).thenReturn(0);

        assertThrows(AjusteInvalidoExcepcion.class, () -> ajusteServicio.registrarAjuste(
                crearSolicitud(TipoAjuste.DECREMENTO, 5, HOY_MEXICO)));

        verify(ajusteRepositorio, never()).save(any());
    }

    @Test
    void registrarConFechaFuturaLanzaExcepcionSinGuardar() {
        assertThrows(AjusteInvalidoExcepcion.class, () -> ajusteServicio.registrarAjuste(
                crearSolicitud(TipoAjuste.INCREMENTO, 5, HOY_MEXICO.plusDays(1))));

        verify(articuloServicio, never()).obtenerEntidadArticulo(anyLong());
        verify(ajusteRepositorio, never()).save(any());
    }

    @Test
    void registrarEnArticuloInactivoLanzaExcepcionSinGuardar() {
        prepararArticuloYBodega(crearArticulo(10, false));

        assertThrows(AjusteInvalidoExcepcion.class, () -> ajusteServicio.registrarAjuste(
                crearSolicitud(TipoAjuste.INCREMENTO, 5, HOY_MEXICO)));

        verify(articuloRepositorio, never()).sumarExistencias(anyLong(), anyInt());
        verify(ajusteRepositorio, never()).save(any());
    }

    @Test
    void registrarEnArticuloInexistenteLanzaExcepcion() {
        when(articuloServicio.obtenerEntidadArticulo(1L))
                .thenThrow(new ArticuloNoEncontradoExcepcion("No existe un artículo con id 1"));

        assertThrows(ArticuloNoEncontradoExcepcion.class, () -> ajusteServicio.registrarAjuste(
                crearSolicitud(TipoAjuste.INCREMENTO, 5, HOY_MEXICO)));

        verify(ajusteRepositorio, never()).save(any());
    }

    @Test
    void registrarEnBodegaInexistenteLanzaExcepcion() {
        when(articuloServicio.obtenerEntidadArticulo(1L)).thenReturn(crearArticulo(10, true));
        when(bodegaRepositorio.findById(1L)).thenReturn(Optional.empty());

        assertThrows(BodegaNoEncontradaExcepcion.class, () -> ajusteServicio.registrarAjuste(
                crearSolicitud(TipoAjuste.INCREMENTO, 5, HOY_MEXICO)));

        verify(ajusteRepositorio, never()).save(any());
    }

    @Test
    void obtenerAjusteInexistenteLanzaExcepcion() {
        when(ajusteRepositorio.findById(99L)).thenReturn(Optional.empty());

        assertThrows(AjusteNoEncontradoExcepcion.class, () -> ajusteServicio.obtenerAjuste(99L));
    }

    @Test
    void listarAjustesPorArticuloValidaExistenciaYDevuelveHistorial() {
        Articulo articulo = crearArticulo(10, true);
        Bodega bodega = Bodega.builder().bodegaId(1L).nombre("Bodega Central").build();
        AjusteInventario ajuste = AjusteInventario.builder()
                .ajusteId(1L).articulo(articulo).bodega(bodega)
                .tipo(TipoAjuste.DECREMENTO).cantidad(2)
                .existenciasAnteriores(12).existenciasPosteriores(10)
                .fechaAjuste(HOY_MEXICO).encargado("Carlos Mendoza").motivo("Merma")
                .build();

        when(articuloServicio.obtenerEntidadArticulo(1L)).thenReturn(articulo);
        when(ajusteRepositorio.findByArticuloArticuloIdOrderByFechaAjusteDescAjusteIdDesc(1L))
                .thenReturn(List.of(ajuste));

        List<AjusteRespuestaDto> historial = ajusteServicio.listarAjustesPorArticulo(1L);

        assertEquals(1, historial.size());
        assertEquals(1L, historial.getFirst().getAjusteId());
    }
}
