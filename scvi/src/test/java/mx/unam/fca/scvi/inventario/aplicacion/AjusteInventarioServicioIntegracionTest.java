package mx.unam.fca.scvi.inventario.aplicacion;

import mx.unam.fca.scvi.inventario.aplicacion.dto.AjusteRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.AjusteSolicitudDto;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.AjusteInvalidoExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.AjusteNoEncontradoExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.ArticuloNoEncontradoExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.BodegaNoEncontradaExcepcion;
import mx.unam.fca.scvi.inventario.dominio.Articulo;
import mx.unam.fca.scvi.inventario.dominio.Bodega;
import mx.unam.fca.scvi.inventario.dominio.TipoAjuste;
import mx.unam.fca.scvi.inventario.dominio.TipoArticulo;
import mx.unam.fca.scvi.inventario.infraestructura.IAjusteInventarioRepositorio;
import mx.unam.fca.scvi.inventario.infraestructura.IArticuloRepositorio;
import mx.unam.fca.scvi.inventario.infraestructura.IBodegaRepositorio;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas de integración de AjusteInventarioServicio contra base de datos H2
 * en memoria (perfil test), sin capa HTTP ni MockMvc.
 * Comprueban la persistencia del ajuste auditable y la actualización atómica
 * de existencias en Articulo.
 *
 * @author Islas López Isis Jezabel Equipo 1
 *
 * Fecha creación: 06-12-2026
 *
 * Fecha modificación: 08-12-2026
 */
@SpringBootTest
@ActiveProfiles("test")
class AjusteInventarioServicioIntegracionTest {

    private static final LocalDate HOY_MEXICO = LocalDate.now(ZoneId.of("America/Mexico_City"));

    @Autowired
    private AjusteInventarioServicio ajusteServicio;

    @Autowired
    private IArticuloRepositorio articuloRepositorio;

    @Autowired
    private IBodegaRepositorio bodegaRepositorio;

    @Autowired
    private IAjusteInventarioRepositorio ajusteRepositorio;

    private Articulo crearArticulo(String codigoBarras, int existencias, boolean activo) {
        return articuloRepositorio.save(Articulo.builder()
                .nombre("Aceite vegetal")
                .codigoBarras(codigoBarras)
                .marca("Nutrioli")
                .proveedor("Distribuidora Centro")
                .unidadMedida("litro")
                .existencias(existencias)
                .existenciasMinimas(5)
                .existenciasMaximas(50)
                .precio(45.00)
                .costo(34.00)
                .tipo(TipoArticulo.NO_PERECEDERO)
                .activo(activo)
                .build());
    }

    private Long crearBodega(String nombre) {
        return bodegaRepositorio.save(Bodega.builder().nombre(nombre).build()).getBodegaId();
    }

    private AjusteSolicitudDto crearSolicitud(Long articuloId, Long bodegaId, TipoAjuste tipo,
                                            int cantidad, String encargado, String motivo) {
        return AjusteSolicitudDto.builder()
                .articuloId(articuloId)
                .bodegaId(bodegaId)
                .tipo(tipo)
                .cantidad(cantidad)
                .fechaAjuste(HOY_MEXICO)
                .encargado(encargado)
                .motivo(motivo)
                .ubicacion("Pasillo 1, Anaquel C")
                .build();
    }

    @Test
    void registrarIncrementoSumaExistenciasYPersisteEnHistorial() {
        Articulo articulo = crearArticulo("7501000000401", 10, true);
        Long bodegaId = crearBodega("Bodega Servicio Integracion 1");

        AjusteRespuestaDto respuesta = ajusteServicio.registrarAjuste(
                crearSolicitud(articulo.getArticuloId(), bodegaId, TipoAjuste.INCREMENTO, 7,
                        "Ana García", "Sobrante en inventario físico"));

        assertNotNull(respuesta.getAjusteId());
        assertEquals(TipoAjuste.INCREMENTO, respuesta.getTipo());
        assertEquals(10, respuesta.getExistenciasAnteriores());
        assertEquals(17, respuesta.getExistenciasPosteriores());
        assertEquals("Bodega Servicio Integracion 1", respuesta.getNombreBodega());
        assertEquals("Ana García", respuesta.getEncargado());

        assertEquals(17, articuloRepositorio.findById(articulo.getArticuloId()).orElseThrow().getExistencias());

        AjusteRespuestaDto consultado = ajusteServicio.obtenerAjuste(respuesta.getAjusteId());
        assertEquals("Sobrante en inventario físico", consultado.getMotivo());

        List<AjusteRespuestaDto> historial = ajusteServicio.listarAjustesPorArticulo(articulo.getArticuloId());
        assertEquals(1, historial.size());
        assertEquals(respuesta.getAjusteId(), historial.getFirst().getAjusteId());
        assertTrue(ajusteServicio.listarAjustes().stream()
                .anyMatch(ajuste -> ajuste.getAjusteId().equals(respuesta.getAjusteId())));
    }

    @Test
    void registrarDecrementoValidoDescuentaExistenciasHastaCero() {
        Articulo articulo = crearArticulo("7501000000402", 8, true);
        Long bodegaId = crearBodega("Bodega Servicio Integracion 2");

        AjusteRespuestaDto respuesta = ajusteServicio.registrarAjuste(
                crearSolicitud(articulo.getArticuloId(), bodegaId, TipoAjuste.DECREMENTO, 8,
                        "Luis Torres", "Merma total por humedad"));

        assertEquals(8, respuesta.getExistenciasAnteriores());
        assertEquals(0, respuesta.getExistenciasPosteriores());
        assertTrue(respuesta.isBajoStock());
        assertEquals(0, articuloRepositorio.findById(articulo.getArticuloId()).orElseThrow().getExistencias());
    }

    @Test
    void registrarDecrementoMayorQueExistenciasLanzaExcepcionYNoAlteraStock() {
        Articulo articulo = crearArticulo("7501000000403", 5, true);
        Long bodegaId = crearBodega("Bodega Servicio Integracion 3");
        long conteoAntes = ajusteRepositorio.count();

        AjusteSolicitudDto solicitud = crearSolicitud(
                articulo.getArticuloId(), bodegaId, TipoAjuste.DECREMENTO, 6,
                "Luis Torres", "Faltante");

        assertThrows(AjusteInvalidoExcepcion.class, () -> ajusteServicio.registrarAjuste(solicitud));

        assertEquals(5, articuloRepositorio.findById(articulo.getArticuloId()).orElseThrow().getExistencias());
        assertEquals(conteoAntes, ajusteRepositorio.count());
    }

    @Test
    void registrarConArticuloInactivoLanzaExcepcionSinModificarStock() {
        Articulo articulo = crearArticulo("7501000000404", 10, false);
        Long bodegaId = crearBodega("Bodega Servicio Integracion 4");

        AjusteSolicitudDto solicitud = crearSolicitud(
                articulo.getArticuloId(), bodegaId, TipoAjuste.INCREMENTO, 2,
                "Ana García", "Conteo");

        assertThrows(AjusteInvalidoExcepcion.class, () -> ajusteServicio.registrarAjuste(solicitud));
        assertEquals(10, articuloRepositorio.findById(articulo.getArticuloId()).orElseThrow().getExistencias());
    }

    @Test
    void registrarEnBodegaInexistenteLanzaExcepcion() {
        Articulo articulo = crearArticulo("7501000000405", 10, true);

        AjusteSolicitudDto solicitud = crearSolicitud(
                articulo.getArticuloId(), 999999L, TipoAjuste.INCREMENTO, 2,
                "Ana García", "Conteo");

        assertThrows(BodegaNoEncontradaExcepcion.class, () -> ajusteServicio.registrarAjuste(solicitud));
    }

    @Test
    void registrarEnArticuloInexistenteLanzaExcepcion() {
        Long bodegaId = crearBodega("Bodega Servicio Integracion 6");

        AjusteSolicitudDto solicitud = crearSolicitud(
                999999L, bodegaId, TipoAjuste.INCREMENTO, 2,
                "Ana García", "Conteo");

        assertThrows(ArticuloNoEncontradoExcepcion.class, () -> ajusteServicio.registrarAjuste(solicitud));
    }

    @Test
    void obtenerAjusteInexistenteLanzaExcepcion() {
        assertThrows(AjusteNoEncontradoExcepcion.class, () -> ajusteServicio.obtenerAjuste(999999L));
    }
}
