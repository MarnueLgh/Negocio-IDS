package mx.unam.fca.scvi.ventas.controller;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.persistence.EntityManager;
import java.util.List;
import mx.unam.fca.scvi.ventas.PruebaDatos;
import mx.unam.fca.scvi.ventas.PruebaIntegracion;
import mx.unam.fca.scvi.ventas.model.Cliente;
import mx.unam.fca.scvi.ventas.model.Empleado;
import mx.unam.fca.scvi.ventas.model.TipoEmpleado;
import mx.unam.fca.scvi.ventas.model.Zona;
import mx.unam.fca.scvi.ventas.service.EmpleadoService;
import mx.unam.fca.scvi.ventas.service.ZonaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Pruebas de integración de V-04 (vendedor asignado a un cliente) desde la API REST hasta la base H2 en memoria.
 * PruebaIntegracion aporta @SpringBootTest, @ActiveProfiles("test") y @Transactional.
 *
 * Subsistema: Ventas.
 *
 * @author González Cruz Daniel Equipo 3
 *
 * Fecha creación: 08-12-2026
 *
 * Fecha modificación: 08-12-2026
 */
@PruebaIntegracion
@AutoConfigureMockMvc
class AsignacionVendedorIntegracionTest {

    private static final String RUTA = "/api/clientes/{id}/vendedor";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private EmpleadoService empleadoService;
    @Autowired
    private ZonaService zonaService;
    @Autowired
    private PruebaDatos datos;
    @Autowired
    private EntityManager entityManager;

    private Zona zona;
    private Zona otraZona;
    private Cliente cliente;
    private Empleado vendedor;
    private Empleado companero;

    /**
     * Registra un cliente y dos vendedores de la misma zona, además de otra zona.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @BeforeEach
    void prepararDatos() {
        zona = datos.zona();
        otraZona = datos.zona();
        cliente = datos.cliente(zona.getZonaId(), 30, "10000.00");
        vendedor = datos.vendedor(zona.getZonaId(), "3.00");
        companero = datos.vendedor(zona.getZonaId(), "3.00");
    }

    /**
     * Asigna un vendedor al cliente mediante la API.
     *
     * @param vendedorId identificador del vendedor; puede ser nulo.
     * @return respuesta para comprobar su contenido.
     * @throws Exception si falla la petición simulada.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private ResultActions asignar(Long vendedorId) throws Exception {
        return mockMvc.perform(put(RUTA, cliente.getClienteId()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"vendedorId\":" + vendedorId + "}"));
    }

    /**
     * Consulta el vendedor asignado leyendo de la base de datos.
     *
     * @param clienteId identificador del cliente.
     * @return respuesta para comprobar su contenido.
     * @throws Exception si falla la petición simulada.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private ResultActions consultar(long clienteId) throws Exception {
        entityManager.flush();
        entityManager.clear();
        return mockMvc.perform(get(RUTA, clienteId));
    }

    /**
     * Comprueba que la consulta muestra al vendedor esperado.
     *
     * @param esperado vendedor asignado.
     * @throws Exception si falla la petición simulada.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private void comprobarAsignado(Empleado esperado) throws Exception {
        consultar(cliente.getClienteId()).andExpect(status().isOk())
                .andExpect(jsonPath("$.clienteId").value(cliente.getClienteId()))
                .andExpect(jsonPath("$.cliente").value(cliente.getNombre()))
                .andExpect(jsonPath("$.vendedorId").value(esperado.getEmpleadoId()))
                .andExpect(jsonPath("$.vendedor").value(esperado.getNombre()))
                .andExpect(jsonPath("$.telefono").value(esperado.getTelefono()));
    }

    /**
     * Comprueba que la consulta responde 404 con el mensaje esperado.
     *
     * @param texto parte del mensaje.
     * @throws Exception si falla la petición simulada.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private void comprobarSinVendedor(String texto) throws Exception {
        consultar(cliente.getClienteId()).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje", containsString(texto)));
    }

    /**
     * Muestra un solo vendedor aunque haya varios en la zona, permite sustituirlo y quitarlo.
     *
     * @throws Exception si falla la petición simulada.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void asignaSustituyeYQuitaAlVendedor() throws Exception {
        comprobarSinVendedor("El cliente " + cliente.getNombre() + " no tiene vendedor asignado");

        asignar(vendedor.getEmpleadoId()).andExpect(status().isOk());
        comprobarAsignado(vendedor);
        asignar(companero.getEmpleadoId()).andExpect(status().isOk());
        comprobarAsignado(companero);

        mockMvc.perform(delete(RUTA, cliente.getClienteId())).andExpect(status().isNoContent());
        comprobarSinVendedor("no tiene vendedor asignado");
    }

    /**
     * Modificar los datos del cliente conserva su vendedor e ignora el que se envíe en ese cuerpo.
     *
     * @throws Exception si falla la petición simulada.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void modificarAlClienteConservaSuVendedor() throws Exception {
        asignar(vendedor.getEmpleadoId()).andExpect(status().isOk());

        mockMvc.perform(put("/api/clientes/{id}", cliente.getClienteId()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\":\"" + cliente.getNombre() + "\",\"rfc\":\"" + cliente.getRfc()
                        + "\",\"domicilio\":\"Calle nueva\",\"telefono\":\"5533333333\",\"diasCredito\":0,"
                        + "\"activo\":true,\"zonaId\":" + zona.getZonaId() + ",\"vendedorId\":"
                        + companero.getEmpleadoId() + "}")).andExpect(status().isOk());

        comprobarAsignado(vendedor);
    }

    /**
     * Unir zonas conserva la asignación; dividir la zona o dar de baja al vendedor la invalidan.
     *
     * @throws Exception si falla la petición simulada.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void avisaCuandoLaAsignacionDejaDeSerValida() throws Exception {
        asignar(vendedor.getEmpleadoId()).andExpect(status().isOk());
        zonaService.unir(zona.getZonaId(), otraZona.getZonaId());
        comprobarAsignado(vendedor);

        empleadoService.baja(TipoEmpleado.VENDEDOR, vendedor.getEmpleadoId());
        comprobarSinVendedor("asigne otro vendedor");

        asignar(companero.getEmpleadoId()).andExpect(status().isOk());
        zonaService.dividir(otraZona.getZonaId(), "Zona dividida V-04", List.of(cliente.getClienteId()));
        comprobarSinVendedor("asigne otro vendedor");
    }

    /**
     * Responde 404 si el cliente o el vendedor no existen y 422 si el vendedor falta o es de otra zona.
     *
     * @throws Exception si falla la petición simulada.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void informaLasAsignacionesInvalidas() throws Exception {
        asignar(999999L).andExpect(status().isNotFound());
        asignar(datos.cajero().getEmpleadoId()).andExpect(status().isNotFound());
        asignar(null).andExpect(status().isUnprocessableContent());
        asignar(datos.vendedor(otraZona.getZonaId(), "3.00").getEmpleadoId())
                .andExpect(status().isUnprocessableContent());
        comprobarSinVendedor("no tiene vendedor asignado");
        consultar(999999L).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Cliente 999999 no encontrado"));
    }
}
