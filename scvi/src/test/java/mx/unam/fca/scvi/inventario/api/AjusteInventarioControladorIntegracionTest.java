package mx.unam.fca.scvi.inventario.api;

import mx.unam.fca.scvi.inventario.dominio.Articulo;
import mx.unam.fca.scvi.inventario.dominio.Bodega;
import mx.unam.fca.scvi.inventario.dominio.TipoArticulo;
import mx.unam.fca.scvi.inventario.infraestructura.IAjusteInventarioRepositorio;
import mx.unam.fca.scvi.inventario.infraestructura.IArticuloRepositorio;
import mx.unam.fca.scvi.inventario.infraestructura.IBodegaRepositorio;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.ZoneId;

import static org.hamcrest.Matchers.hasItem;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas de integración de la API de ajustes de inventario (INV-11):
 * controlador, servicio, repositorios y base H2 en memoria (perfil test).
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
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AjusteInventarioControladorIntegracionTest {

    private static final String RUTA = "/api/inventario/ajustes";
    private static final LocalDate HOY_MEXICO = LocalDate.now(ZoneId.of("America/Mexico_City"));

    @Autowired
    private MockMvc mockMvc;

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

    private String crearJson(Long articuloId, Long bodegaId, String tipo, int cantidad,
                             String encargado, String motivo) {
        String encargadoJson = encargado == null ? "null" : "\"" + encargado + "\"";
        String motivoJson = motivo == null ? "null" : "\"" + motivo + "\"";
        return """
                {
                  "articuloId": %d,
                  "bodegaId": %d,
                  "tipo": "%s",
                  "cantidad": %d,
                  "fechaAjuste": "%s",
                  "encargado": %s,
                  "motivo": %s,
                  "ubicacion": "Pasillo 1, Anaquel C"
                }
                """.formatted(articuloId, bodegaId, tipo, cantidad, HOY_MEXICO, encargadoJson, motivoJson);
    }

    @Test
    void registrarIncrementoDevuelve200SumaExistenciasYSeConsultaEnHistorial() throws Exception {
        Articulo articulo = crearArticulo("7501000000301", 10, true);
        Long bodegaId = crearBodega("Bodega Ajuste 1");

        mockMvc.perform(post(RUTA).contentType(MediaType.APPLICATION_JSON)
                        .content(crearJson(articulo.getArticuloId(), bodegaId, "INCREMENTO", 7,
                                "Ana García", "Sobrante en inventario físico")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ajusteId").isNumber())
                .andExpect(jsonPath("$.tipo").value("INCREMENTO"))
                .andExpect(jsonPath("$.existenciasAnteriores").value(10))
                .andExpect(jsonPath("$.existenciasPosteriores").value(17))
                .andExpect(jsonPath("$.nombreBodega").value("Bodega Ajuste 1"))
                .andExpect(jsonPath("$.encargado").value("Ana García"));

        assertEquals(17, articuloRepositorio.findById(articulo.getArticuloId()).orElseThrow().getExistencias());

        mockMvc.perform(get(RUTA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].articuloId", hasItem(articulo.getArticuloId().intValue())));

        mockMvc.perform(get(RUTA + "/articulo/" + articulo.getArticuloId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].motivo").value("Sobrante en inventario físico"));
    }

    @Test
    void registrarDecrementoValidoDevuelve200YDescuentaExistenciasHastaCero() throws Exception {
        Articulo articulo = crearArticulo("7501000000302", 8, true);
        Long bodegaId = crearBodega("Bodega Ajuste 2");

        mockMvc.perform(post(RUTA).contentType(MediaType.APPLICATION_JSON)
                        .content(crearJson(articulo.getArticuloId(), bodegaId, "DECREMENTO", 8,
                                "Luis Torres", "Merma total por humedad")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.existenciasAnteriores").value(8))
                .andExpect(jsonPath("$.existenciasPosteriores").value(0))
                .andExpect(jsonPath("$.bajoStock").value(true));

        assertEquals(0, articuloRepositorio.findById(articulo.getArticuloId()).orElseThrow().getExistencias());
    }

    @Test
    void registrarDecrementoMayorQueExistenciasDevuelve400YNoAlteraStock() throws Exception {
        Articulo articulo = crearArticulo("7501000000303", 5, true);
        Long bodegaId = crearBodega("Bodega Ajuste 3");
        long conteoAntes = ajusteRepositorio.count();

        mockMvc.perform(post(RUTA).contentType(MediaType.APPLICATION_JSON)
                        .content(crearJson(articulo.getArticuloId(), bodegaId, "DECREMENTO", 6,
                                "Luis Torres", "Faltante")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.estado").value(400));

        assertEquals(5, articuloRepositorio.findById(articulo.getArticuloId()).orElseThrow().getExistencias());
        assertEquals(conteoAntes, ajusteRepositorio.count());
    }

    @Test
    void registrarSinMotivoNiEncargadoDevuelve400ConDetalles() throws Exception {
        Articulo articulo = crearArticulo("7501000000304", 10, true);
        Long bodegaId = crearBodega("Bodega Ajuste 4");

        mockMvc.perform(post(RUTA).contentType(MediaType.APPLICATION_JSON)
                        .content(crearJson(articulo.getArticuloId(), bodegaId, "INCREMENTO", 2, "", null)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles.encargado").exists())
                .andExpect(jsonPath("$.detalles.motivo").exists());
    }

    @Test
    void registrarConArticuloInactivoDevuelve400() throws Exception {
        Articulo articulo = crearArticulo("7501000000305", 10, false);
        Long bodegaId = crearBodega("Bodega Ajuste 5");

        mockMvc.perform(post(RUTA).contentType(MediaType.APPLICATION_JSON)
                        .content(crearJson(articulo.getArticuloId(), bodegaId, "INCREMENTO", 2,
                                "Ana García", "Conteo")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void registrarEnBodegaInexistenteDevuelve404() throws Exception {
        Articulo articulo = crearArticulo("7501000000306", 10, true);

        mockMvc.perform(post(RUTA).contentType(MediaType.APPLICATION_JSON)
                        .content(crearJson(articulo.getArticuloId(), 999999L, "INCREMENTO", 2,
                                "Ana García", "Conteo")))
                .andExpect(status().isNotFound());
    }

    @Test
    void obtenerAjusteInexistenteDevuelve404() throws Exception {
        mockMvc.perform(get(RUTA + "/999999"))
                .andExpect(status().isNotFound());
    }
}
