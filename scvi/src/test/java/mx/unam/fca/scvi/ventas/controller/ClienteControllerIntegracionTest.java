package mx.unam.fca.scvi.ventas.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import mx.unam.fca.scvi.ventas.PruebaDatos;
import mx.unam.fca.scvi.ventas.PruebaIntegracion;
import mx.unam.fca.scvi.ventas.common.ReglaNegocioException;
import mx.unam.fca.scvi.ventas.model.Cliente;
import mx.unam.fca.scvi.ventas.model.Empleado;
import mx.unam.fca.scvi.ventas.model.FormaPago;
import mx.unam.fca.scvi.ventas.model.Zona;
import mx.unam.fca.scvi.ventas.service.ClienteService;
import mx.unam.fca.scvi.ventas.service.CorteCajaService;
import mx.unam.fca.scvi.ventas.service.FacturacionService;
import mx.unam.fca.scvi.ventas.service.PedidoService;
import mx.unam.fca.scvi.ventas.service.VentaDirectaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Pruebas de integración de V-22 (modificar cliente) desde la API REST hasta la base H2 en memoria.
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
class ClienteControllerIntegracionTest {

    private static final List<String> TABLAS_HISTORICO = List.of("Venta", "VentaDetalle", "Pago", "Ticket", "Pedido",
            "DetallePedido", "Factura", "FacturaDetalle", "CuentaPorCobrar", "Comision");

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ClienteService clienteService;
    @Autowired
    private PedidoService pedidoService;
    @Autowired
    private FacturacionService facturacionService;
    @Autowired
    private VentaDirectaService ventaService;
    @Autowired
    private CorteCajaService corteService;
    @Autowired
    private PruebaDatos datos;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private JdbcTemplate jdbc;

    private Zona zona;
    private Cliente cliente;

    /**
     * Registra en una zona nueva el cliente que usan las pruebas.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @BeforeEach
    void prepararCliente() {
        zona = datos.zona();
        cliente = clienteService.registrar(new Cliente(null, "Ferretería Quetzal", "FQU010101AB1", "Calle 1",
                "5511111111", "5522222222", "Ana", new BigDecimal("10000.00"), 30, true, zona.getZonaId()));
    }

    /**
     * Envía una actualización parcial del cliente indicado.
     *
     * @param clienteId identificador del cliente.
     * @param cuerpo JSON de la petición.
     * @return respuesta para comprobar su contenido.
     * @throws Exception si falla la petición simulada.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private ResultActions enviarActualizacion(long clienteId, String cuerpo) throws Exception {
        return mockMvc.perform(patch("/api/clientes/{id}", clienteId)
                .contentType(MediaType.APPLICATION_JSON).content(cuerpo));
    }

    /**
     * Crea la solicitud de un pedido a crédito de dos artículos (total de 232.00).
     *
     * @param vendedor vendedor de la zona del cliente.
     * @return solicitud del pedido.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private PedidoService.Solicitud crearSolicitudPedido(Empleado vendedor) {
        return new PedidoService.Solicitud(cliente.getClienteId(), vendedor.getEmpleadoId(), null,
                LocalDate.now().plusDays(1), List.of(new PedidoService.Solicitud.Linea("ART-001", 2, false)));
    }

    /**
     * Lee directamente de la base todas las filas de las tablas del histórico de ventas.
     *
     * @return filas de cada tabla.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private Map<String, List<Map<String, Object>>> consultarHistorico() {
        entityManager.flush();
        Map<String, List<Map<String, Object>>> historico = new LinkedHashMap<>();
        for (String tabla : TABLAS_HISTORICO) {
            // El orden fijo por la primera columna (la llave primaria) permite comparar las listas.
            historico.put(tabla, jdbc.queryForList("SELECT * FROM " + tabla + " ORDER BY 1"));
        }
        return historico;
    }

    /**
     * La búsqueda acepta parte del nombre sin distinguir mayúsculas.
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
    void buscaPorNombreParcial() throws Exception {
        datos.cliente(zona.getZonaId(), 0, "0.00");

        mockMvc.perform(get("/api/clientes/buscar").param("criterio", "qUeTzAl"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].clienteId").value(cliente.getClienteId()));
    }

    /**
     * La búsqueda acepta el RFC completo o parcial, en minúsculas.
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
    void buscaPorRfcCompletoOParcial() throws Exception {
        for (String criterio : List.of("fqu010101ab1", "FQU01")) {
            mockMvc.perform(get("/api/clientes/buscar").param("criterio", criterio))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].rfc").value("FQU010101AB1"));
        }
    }

    /**
     * Los comodines de LIKE se buscan como texto y no devuelven todos los clientes.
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
    void trataLosComodinesComoTexto() throws Exception {
        for (String criterio : List.of("%", "_", "!")) {
            mockMvc.perform(get("/api/clientes/buscar").param("criterio", criterio))
                    .andExpect(status().isNotFound());
        }
    }

    /**
     * La búsqueda responde 404 sin coincidencias, 422 con criterio vacío y 400 sin el parámetro.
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
    void informaLasBusquedasSinResultadoOInvalidas() throws Exception {
        mockMvc.perform(get("/api/clientes/buscar").param("criterio", "inexistente"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/clientes/buscar").param("criterio", " "))
                .andExpect(status().isUnprocessableContent());
        mockMvc.perform(get("/api/clientes/buscar")).andExpect(status().isBadRequest());
    }

    /**
     * Guarda los tres datos editables e ignora cualquier otro campo enviado.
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
    void guardaSoloLosDatosEditables() throws Exception {
        enviarActualizacion(cliente.getClienteId(), """
                {"telefono": "5599999999", "contacto": "Luis", "limiteCredito": 2500.50,
                 "nombre": "Otro", "rfc": "OTR010101AB1", "diasCredito": 90, "activo": false}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.telefono").value("5599999999"))
                .andExpect(jsonPath("$.contacto").value("Luis"))
                .andExpect(jsonPath("$.limiteCredito").value(2500.50));

        entityManager.clear();
        Cliente guardado = clienteService.obtener(cliente.getClienteId());
        assertEquals(new Cliente(cliente.getClienteId(), "Ferretería Quetzal", "FQU010101AB1", "Calle 1",
                "5599999999", "5522222222", "Luis", new BigDecimal("2500.50"), 30, true, zona.getZonaId()), guardado);
    }

    /**
     * Responde 404 si el cliente no existe, 422 si los datos son inválidos y 400 si el JSON no es legible.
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
    void informaLasActualizacionesInvalidas() throws Exception {
        enviarActualizacion(999999L, "{\"telefono\": \"5599999999\"}").andExpect(status().isNotFound());
        enviarActualizacion(cliente.getClienteId(), "{\"limiteCredito\": -1}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.mensaje").value("El límite de crédito no puede ser negativo"));
        enviarActualizacion(cliente.getClienteId(), "{}").andExpect(status().isUnprocessableContent());
        enviarActualizacion(cliente.getClienteId(), "{\"limiteCredito\": \"abc\"}")
                .andExpect(status().isBadRequest());
    }

    /**
     * Modificar al cliente no altera ninguna fila del histórico, y el nuevo límite rige los pedidos posteriores.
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
    void conservaElHistoricoYAplicaElNuevoLimiteALosPedidosPosteriores() throws Exception {
        Empleado vendedor = datos.vendedor(zona.getZonaId(), "3.00");
        long pedidoId = pedidoService.crear(crearSolicitudPedido(vendedor)).pedido().getPedidoId();
        pedidoService.entregar(pedidoId);
        facturacionService.facturarPedido(pedidoId, null);
        Empleado cajero = datos.cajero();
        corteService.abrir(cajero.getEmpleadoId(), 1, new BigDecimal("500.00"));
        ventaService.registrar(new VentaDirectaService.Solicitud(cajero.getEmpleadoId(),
                List.of(new VentaDirectaService.Solicitud.Linea("ART-001", 1)), FormaPago.TARJETA, null,
                cliente.getClienteId(), true));
        Map<String, List<Map<String, Object>>> historicoAnterior = consultarHistorico();
        historicoAnterior.forEach((tabla, filas) -> assertFalse(filas.isEmpty(), "Sin datos en " + tabla));

        enviarActualizacion(cliente.getClienteId(), """
                {"telefono": "5599999999", "contacto": "Luis", "limiteCredito": 100.00}""")
                .andExpect(status().isOk());

        assertEquals(historicoAnterior, consultarHistorico());
        assertThrows(ReglaNegocioException.class, () -> pedidoService.crear(crearSolicitudPedido(vendedor)));
    }
}
