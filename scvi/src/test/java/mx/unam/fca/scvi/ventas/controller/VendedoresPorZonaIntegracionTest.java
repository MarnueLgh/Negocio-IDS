package mx.unam.fca.scvi.ventas.controller;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import mx.unam.fca.scvi.ventas.PruebaDatos;
import mx.unam.fca.scvi.ventas.PruebaIntegracion;
import mx.unam.fca.scvi.ventas.common.ReglaNegocioException;
import mx.unam.fca.scvi.ventas.common.Reglas;
import mx.unam.fca.scvi.ventas.model.Cliente;
import mx.unam.fca.scvi.ventas.model.Empleado;
import mx.unam.fca.scvi.ventas.model.TipoEmpleado;
import mx.unam.fca.scvi.ventas.model.Zona;
import mx.unam.fca.scvi.ventas.service.EmpleadoService;
import mx.unam.fca.scvi.ventas.service.PedidoService;
import mx.unam.fca.scvi.ventas.service.ZonaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Pruebas de integración de V-05 (vendedores por zona) desde la API REST hasta la base H2 en memoria.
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
class VendedoresPorZonaIntegracionTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private EmpleadoService empleadoService;
    @Autowired
    private ZonaService zonaService;
    @Autowired
    private PedidoService pedidoService;
    @Autowired
    private PruebaDatos datos;
    @Autowired
    private EntityManager entityManager;

    private Zona norte;
    private Zona sur;
    private Zona centro;
    private Empleado vendedor;

    /**
     * Registra tres zonas y un vendedor que solo atiende la primera.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @BeforeEach
    void prepararDatos() {
        norte = datos.zona();
        sur = datos.zona();
        centro = datos.zona();
        vendedor = datos.vendedor(norte.getZonaId(), "3.00");
    }

    /**
     * Crea el cuerpo JSON de un vendedor con varias zonas.
     *
     * @param zonas zonas del vendedor.
     * @return cuerpo JSON.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private String crearCuerpo(Zona... zonas) {
        List<Long> zonaIds = Arrays.stream(zonas).map(Zona::getZonaId).toList();
        return "{\"nombre\":\"Laura\",\"telefono\":\"5511111111\",\"domicilio\":\"Calle 1\","
                + "\"porcentajeComision\":3,\"zonaIds\":" + zonaIds + "}";
    }

    /**
     * Asigna zonas al vendedor mediante la API y vacía el contexto para leer después de la base de datos.
     *
     * @param zonas zonas del vendedor.
     * @return respuesta para comprobar su contenido.
     * @throws Exception si falla la petición simulada.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private ResultActions asignarZonas(Zona... zonas) throws Exception {
        ResultActions respuesta = mockMvc.perform(put("/api/vendedores/{id}", vendedor.getEmpleadoId())
                .contentType(MediaType.APPLICATION_JSON).content(crearCuerpo(zonas)));
        entityManager.flush();
        entityManager.clear();
        return respuesta;
    }

    /**
     * Consulta los vendedores de una zona.
     *
     * @param zonaId identificador de la zona.
     * @return respuesta para comprobar su contenido.
     * @throws Exception si falla la petición simulada.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private ResultActions consultar(long zonaId) throws Exception {
        return mockMvc.perform(get("/api/reportes/zonas/vendedores").param("zonaId", String.valueOf(zonaId)));
    }

    /**
     * Comprueba que una zona muestra solo al vendedor de la prueba.
     *
     * @param zona zona consultada.
     * @throws Exception si falla la petición simulada.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private void comprobarAsignado(Zona zona) throws Exception {
        consultar(zona.getZonaId()).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].vendedorId", contains(vendedor.getEmpleadoId().intValue())));
    }

    /**
     * Comprueba que una zona informa que no tiene vendedores.
     *
     * @param zona zona consultada.
     * @throws Exception si falla la petición simulada.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private void comprobarSinVendedores(Zona zona) throws Exception {
        consultar(zona.getZonaId()).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("La zona " + zona.getNombre() + " no tiene vendedores asignados"));
    }

    /**
     * El vendedor aparece en cada zona que atiende, tanto al filtrar como en el listado general.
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
    void muestraAlVendedorEnCadaUnaDeSusZonas() throws Exception {
        asignarZonas(norte, sur).andExpect(status().isOk())
                .andExpect(jsonPath("$.zonaId").value(norte.getZonaId()));

        comprobarAsignado(norte);
        comprobarAsignado(sur);
        comprobarSinVendedores(centro);
        mockMvc.perform(get("/api/reportes/zonas/vendedores")).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.vendedorId == " + vendedor.getEmpleadoId() + ")]", hasSize(2)));
        mockMvc.perform(get("/api/vendedores/{id}", vendedor.getEmpleadoId())).andExpect(status().isOk())
                .andExpect(jsonPath("$.zonaIds", containsInAnyOrder(norte.getZonaId().intValue(),
                        sur.getZonaId().intValue())));
    }

    /**
     * Registra un vendedor con varias zonas, reemplaza su lista y rechaza una lista vacía.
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
    void registraYReemplazaLasZonas() throws Exception {
        mockMvc.perform(post("/api/vendedores").contentType(MediaType.APPLICATION_JSON)
                        .content(crearCuerpo(sur, centro))).andExpect(status().isCreated())
                .andExpect(jsonPath("$.zonaId").value(sur.getZonaId()))
                .andExpect(jsonPath("$.zonaIds", hasSize(2)));
        consultar(centro.getZonaId()).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));

        asignarZonas(sur).andExpect(status().isOk()).andExpect(jsonPath("$.zonaId").value(sur.getZonaId()));
        comprobarSinVendedores(norte);
        asignarZonas().andExpect(status().isUnprocessableContent());
    }

    /**
     * Omite a los vendedores dados de baja e indica cuando la zona no existe.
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
    void indicaCuandoNoHayVendedoresOLaZonaNoExiste() throws Exception {
        empleadoService.baja(TipoEmpleado.VENDEDOR, vendedor.getEmpleadoId());

        comprobarSinVendedores(norte);
        consultar(999999L).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value(Reglas.ID_INEXISTENTE));
    }

    /**
     * El vendedor atiende y vende a clientes de cualquiera de sus zonas, pero no de otras.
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
    void vendeAClientesDeTodasSusZonas() throws Exception {
        asignarZonas(norte, sur);
        Cliente clienteSur = datos.cliente(sur.getZonaId(), 30, "10000.00");
        Cliente clienteCentro = datos.cliente(centro.getZonaId(), 30, "10000.00");

        assertEquals(clienteSur.getClienteId(), crearPedido(clienteSur).pedido().getClienteId());
        assertThrows(ReglaNegocioException.class, () -> crearPedido(clienteCentro));
        mockMvc.perform(get("/api/reportes/vendedores/{id}/clientes", vendedor.getEmpleadoId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].clienteId", contains(clienteSur.getClienteId().intValue())));
        mockMvc.perform(get("/api/reportes/clientes/{id}/vendedores", clienteSur.getClienteId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].vendedorId", contains(vendedor.getEmpleadoId().intValue())))
                .andExpect(jsonPath("$[*].zona", contains(sur.getNombre())));
    }

    /**
     * Crea un pedido del vendedor.
     *
     * @param cliente cliente del pedido.
     * @return pedido creado.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private PedidoService.Resultado crearPedido(Cliente cliente) {
        return pedidoService.crear(new PedidoService.Solicitud(cliente.getClienteId(), vendedor.getEmpleadoId(), null,
                LocalDate.now().plusDays(1), List.of(new PedidoService.Solicitud.Linea("ART-001", 1, false))));
    }

    /**
     * Al unir zonas el vendedor conserva las demás, sin repetir la destino; una zona adicional no se puede eliminar.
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
    void unirZonasConservaLasDemas() throws Exception {
        asignarZonas(norte, sur);
        assertThrows(ReglaNegocioException.class, () -> zonaService.eliminar(sur.getZonaId()));

        assertEquals(1, zonaService.unir(norte.getZonaId(), centro.getZonaId()).vendedoresMovidos());
        comprobarSinVendedores(norte);
        comprobarAsignado(sur);
        comprobarAsignado(centro);

        assertEquals(1, zonaService.unir(sur.getZonaId(), centro.getZonaId()).vendedoresMovidos());
        entityManager.clear();
        Empleado actual = empleadoService.obtener(TipoEmpleado.VENDEDOR, vendedor.getEmpleadoId());
        assertEquals(centro.getZonaId(), actual.getZonaId());
        assertEquals(1, actual.getZonaIds().size());
        comprobarAsignado(centro);
    }
}
