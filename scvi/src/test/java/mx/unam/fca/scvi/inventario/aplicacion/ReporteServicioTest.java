package mx.unam.fca.scvi.inventario.aplicacion;

import mx.unam.fca.scvi.inventario.aplicacion.dto.ArticuloRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.ReglaNegocioInventarioExcepcion;
import mx.unam.fca.scvi.inventario.dominio.Articulo;
import mx.unam.fca.scvi.inventario.dominio.TipoAjuste;
import mx.unam.fca.scvi.inventario.infraestructura.IArticuloRepositorio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias de los reportes de inventario (INV-13): costo total y
 * baja salida. Se simula el repositorio con Mockito.
 *
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@ExtendWith(MockitoExtension.class)
class ReporteServicioTest {

    @Mock
    private IArticuloRepositorio articuloRepositorio;

    @InjectMocks
    private ReporteServicio reporteServicio;

    @Test
    void calcularCostoTotalInventario_sinArticulos_devuelveCero() {
        when(articuloRepositorio.calcularCostoTotalInventario()).thenReturn(null);

        assertEquals(0.0, reporteServicio.calcularCostoTotalInventario().getCostoTotal());
    }

    @Test
    void consultarArticulosBajaSalida_treintaDias_buscaDecrementosDesdeEsaFecha() {
        LocalDate desde = LocalDate.now(ZoneId.of("America/Mexico_City")).minusDays(30);
        Articulo sinSalida = Articulo.builder().articuloId(3L).nombre("Cal agrícola").existencias(40).build();
        when(articuloRepositorio.listarArticulosSinSalidaDesde(desde, TipoAjuste.DECREMENTO))
                .thenReturn(List.of(sinSalida));

        List<ArticuloRespuestaDto> reporte = reporteServicio.consultarArticulosBajaSalida(30);

        assertEquals(1, reporte.size());
        assertEquals(3L, reporte.get(0).getArticuloId());
    }

    @Test
    void consultarArticulosBajaSalida_diasCero_lanzaReglaNegocio() {
        assertThrows(ReglaNegocioInventarioExcepcion.class, () -> reporteServicio.consultarArticulosBajaSalida(0));
    }

    @Test
    void listarInventarioGeneral_existenciasEnElMinimo_marcaBajoStock() {
        Articulo enMinimo = Articulo.builder().articuloId(1L).nombre("Urea").existencias(5).existenciasMinimas(5)
                .build();
        when(articuloRepositorio.findByActivoTrue()).thenReturn(List.of(enMinimo));

        List<ArticuloRespuestaDto> reporte = reporteServicio.listarInventarioGeneral();

        assertTrue(reporte.get(0).isBajoStock());
    }
}
