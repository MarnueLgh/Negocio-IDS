package mx.unam.fca.scvi.ventas.controller;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import mx.unam.fca.scvi.ventas.PruebaDatos;
import mx.unam.fca.scvi.ventas.PruebaIntegracion;
import mx.unam.fca.scvi.ventas.dao.PedidoDao;
import mx.unam.fca.scvi.ventas.model.Cliente;
import mx.unam.fca.scvi.ventas.model.Empleado;
import mx.unam.fca.scvi.ventas.model.EstadoPedido;
import mx.unam.fca.scvi.ventas.model.Pedido;
import mx.unam.fca.scvi.ventas.model.Zona;
import mx.unam.fca.scvi.ventas.service.ClienteService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Pruebas de integración de V-37 (listar pedidos generales) desde la API REST hasta la base H2 en memoria.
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
class PedidoControllerListadoIntegracionTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private PedidoDao pedidoDao;
    @Autowired
    private ClienteService clienteService;
    @Autowired
    private PruebaDatos datos;

    private Cliente cliente;
    private Empleado vendedor;

    /**
     * Registra el cliente y el vendedor de los pedidos.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @BeforeEach
    void prepararDatos() {
        Zona zona = datos.zona();
        vendedor = datos.vendedor(zona.getZonaId(), "3.00");
        cliente = datos.cliente(zona.getZonaId(), 30, "10000.00");
    }

    /**
     * Guarda un pedido de 116.00 con la fecha y el estado indicados.
     *
     * @param fechaPedido fecha de registro.
     * @param estado estado del pedido.
     * @return identificador del pedido como entero, igual que se lee del JSON.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private int crearPedido(String fechaPedido, EstadoPedido estado) {
        LocalDate fecha = LocalDate.parse(fechaPedido);
        return pedidoDao.insertarPedido(new Pedido(null, fecha, fecha.plusDays(5), cliente.getClienteId(),
                vendedor.getEmpleadoId(), 30, new BigDecimal("100.00"), new BigDecimal("16.00"),
                new BigDecimal("116.00"), estado)).getPedidoId().intValue();
    }

    /**
     * Lista los pedidos de todos los estados por fecha en ambos sentidos, con los más recientes primero por defecto.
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
    void ordenaPorFechaLosPedidosDeTodosLosEstados() throws Exception {
        int intermedio = crearPedido("2026-03-10", EstadoPedido.ENTREGADO);
        int reciente = crearPedido("2026-09-01", EstadoPedido.CANCELADO);
        int antiguo = crearPedido("2025-12-31", EstadoPedido.FACTURADO);
        int mismaFecha = crearPedido("2026-03-10", EstadoPedido.PENDIENTE);

        mockMvc.perform(get("/api/pedidos")).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].pedidoId", contains(reciente, mismaFecha, intermedio, antiguo)))
                .andExpect(jsonPath("$[*].estado", contains("CANCELADO", "PENDIENTE", "ENTREGADO", "FACTURADO")));
        mockMvc.perform(get("/api/pedidos").param("orden", "DESCENDENTE")).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].pedidoId", contains(reciente, mismaFecha, intermedio, antiguo)));
        mockMvc.perform(get("/api/pedidos").param("orden", "ASCENDENTE")).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].pedidoId", contains(antiguo, intermedio, mismaFecha, reciente)));
    }

    /**
     * Cada fila trae las columnas de la historia, incluso si el cliente ya fue dado de baja.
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
    void muestraLosDatosDelPedidoAunqueElClienteEsteDeBaja() throws Exception {
        int pedidoId = crearPedido("2026-03-10", EstadoPedido.FACTURADO);
        clienteService.baja(cliente.getClienteId());

        mockMvc.perform(get("/api/pedidos")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].pedidoId").value(pedidoId))
                .andExpect(jsonPath("$[0].clienteId").value(cliente.getClienteId()))
                .andExpect(jsonPath("$[0].cliente").value(cliente.getNombre()))
                .andExpect(jsonPath("$[0].fechaPedido").value("2026-03-10"))
                .andExpect(jsonPath("$[0].total").value(116.00))
                .andExpect(jsonPath("$[0].estado").value("FACTURADO"));
    }

    /**
     * Responde 404 si no hay pedidos y 400 si el orden no es válido.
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
    void informaCuandoNoHayPedidosOElOrdenEsInvalido() throws Exception {
        mockMvc.perform(get("/api/pedidos")).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/pedidos").param("orden", "otro")).andExpect(status().isBadRequest());
    }
}
