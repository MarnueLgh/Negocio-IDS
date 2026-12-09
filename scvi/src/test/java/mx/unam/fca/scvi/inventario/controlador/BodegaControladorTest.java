package mx.unam.fca.scvi.inventario.controlador;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@ActiveProfiles("test") // Levanta base de datos H2 en memoria según los acuerdos del equipo
class BodegaControladorTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void integrar_RegistrarBodegaExitosa() throws Exception {
        String nuevaBodega = """
                {"nombre": "Bodega Sur", "descripcion": "Bodega de refacciones"}
                """;

        mockMvc.perform(post("/api/bodegas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(nuevaBodega))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bodegaId").exists())
                .andExpect(jsonPath("$.nombre").value("Bodega Sur"))
                .andExpect(jsonPath("$.descripcion").value("Bodega de refacciones"));

        mockMvc.perform(get("/api/bodegas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.nombre == 'Bodega Sur')]").exists());
    }

    @Test
    void integrar_RechazarBodegaSinNombre() throws Exception {
        String bodegaInvalida = """
                {"nombre": "", "descripcion": "Sin nombre"}
                """;

        mockMvc.perform(post("/api/bodegas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodegaInvalida))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("El nombre de la bodega es un campo obligatorio."));
    }

    @Test
    void integrar_ConsultarBodegaInexistente() throws Exception {
        mockMvc.perform(get("/api/bodegas/999999")).andExpect(status().isNotFound());
    }
}
