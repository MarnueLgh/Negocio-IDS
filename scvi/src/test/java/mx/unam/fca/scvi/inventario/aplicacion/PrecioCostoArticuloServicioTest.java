package mx.unam.fca.scvi.inventario.aplicacion;

import mx.unam.fca.scvi.inventario.aplicacion.dto.ArticuloPrecioCostoSolicitudDto;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.ReglaNegocioInventarioExcepcion;
import mx.unam.fca.scvi.inventario.dominio.Articulo;
import mx.unam.fca.scvi.inventario.dominio.HistorialPrecioCosto;
import mx.unam.fca.scvi.inventario.dominio.OrigenCambioPrecioCosto;
import mx.unam.fca.scvi.inventario.dominio.Recepcion;
import mx.unam.fca.scvi.inventario.infraestructura.IArticuloRepositorio;
import mx.unam.fca.scvi.inventario.infraestructura.IHistorialPrecioCostoRepositorio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias del cambio de precio y costo de un artículo: manual
 * (INV-06, origen MANUAL) y automático al recibir mercancía (INV-08, origen
 * RESTOCK). Cada cambio debe quedar en HistorialPrecioCosto.
 *
 * @author González Saucedo Oscar Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@ExtendWith(MockitoExtension.class)
class PrecioCostoArticuloServicioTest {

    @Mock
    private IArticuloRepositorio articuloRepositorio;

    @Mock
    private IHistorialPrecioCostoRepositorio historialRepositorio;

    @InjectMocks
    private ArticuloServicio articuloServicio;

    private Articulo articulo(boolean activo) {
        return Articulo.builder().articuloId(1L).nombre("Fertilizante 20kg")
                .precio(250.0).costo(180.0).activo(activo).build();
    }

    @Test
    void actualizarPrecioCosto_precioNuevo_guardaHistorialManual() {
        when(articuloRepositorio.findById(1L)).thenReturn(Optional.of(articulo(true)));
        ArticuloPrecioCostoSolicitudDto solicitud = new ArticuloPrecioCostoSolicitudDto(275.0, null, "Aumento");

        articuloServicio.actualizarPrecioCosto(1L, solicitud);

        ArgumentCaptor<HistorialPrecioCosto> captor = ArgumentCaptor.forClass(HistorialPrecioCosto.class);
        verify(historialRepositorio).save(captor.capture());
        assertEquals(OrigenCambioPrecioCosto.MANUAL, captor.getValue().getOrigen());
        assertEquals(275.0, captor.getValue().getPrecioNuevo());
    }

    @Test
    void actualizarPrecioCosto_sinCambios_lanzaReglaNegocio() {
        when(articuloRepositorio.findById(1L)).thenReturn(Optional.of(articulo(true)));
        ArticuloPrecioCostoSolicitudDto solicitud = new ArticuloPrecioCostoSolicitudDto(250.0, 180.0, "Igual");

        assertThrows(ReglaNegocioInventarioExcepcion.class,
                () -> articuloServicio.actualizarPrecioCosto(1L, solicitud));
        verify(historialRepositorio, never()).save(any());
    }

    @Test
    void actualizarPrecioCosto_articuloInactivo_lanzaReglaNegocio() {
        when(articuloRepositorio.findById(1L)).thenReturn(Optional.of(articulo(false)));
        ArticuloPrecioCostoSolicitudDto solicitud = new ArticuloPrecioCostoSolicitudDto(300.0, null, "Cambio");

        assertThrows(ReglaNegocioInventarioExcepcion.class,
                () -> articuloServicio.actualizarPrecioCosto(1L, solicitud));
    }

    @Test
    void actualizarCostoPorRestock_costoDistinto_actualizaYGuardaHistorialRestock() {
        Articulo articulo = articulo(true);
        Recepcion recepcion = Recepcion.builder().recepcionId(7L).build();

        boolean actualizado = articuloServicio.actualizarCostoPorRestock(articulo, recepcion, 195.0);

        assertTrue(actualizado);
        verify(articuloRepositorio).actualizarCosto(1L, 195.0);
        ArgumentCaptor<HistorialPrecioCosto> captor = ArgumentCaptor.forClass(HistorialPrecioCosto.class);
        verify(historialRepositorio).save(captor.capture());
        assertEquals(OrigenCambioPrecioCosto.RESTOCK, captor.getValue().getOrigen());
    }

    @Test
    void actualizarCostoPorRestock_costoIgual_noGuardaHistorial() {
        boolean actualizado = articuloServicio.actualizarCostoPorRestock(
                articulo(true), Recepcion.builder().recepcionId(8L).build(), 180.0);

        assertFalse(actualizado);
        verify(historialRepositorio, never()).save(any());
    }
}
