package mx.unam.fca.scvi.ventas.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import mx.unam.fca.scvi.ventas.PruebaDatos;
import mx.unam.fca.scvi.ventas.PruebaIntegracion;
import mx.unam.fca.scvi.ventas.integracion.InventarioGateway;
import mx.unam.fca.scvi.ventas.model.Cliente;
import mx.unam.fca.scvi.ventas.model.Empleado;
import mx.unam.fca.scvi.ventas.model.Factura;
import mx.unam.fca.scvi.ventas.model.Zona;
import mx.unam.fca.scvi.ventas.service.FacturacionService;
import mx.unam.fca.scvi.ventas.service.PedidoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Pruebas de integración de V-34 (modificar pedido) desde la API REST hasta la base H2 en memoria.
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
class PedidoControllerIntegracionTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private PedidoService pedidoService;
    @Autowired
    private FacturacionService facturacionService;
    @Autowired
    private InventarioGateway inventario;
    @Autowired
    private PruebaDatos datos;
    @Autowired
    private EntityManager entityManager;

    private Cliente cliente;
    private Empleado vendedor;

    /**
     * Registra un vendedor y un cliente con 30 días y 1000.00 de crédito.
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
        cliente = datos.cliente(zona.getZonaId(), 30, "1000.00");
    }

    /**
     * Crea un pedido a crédito con una sola línea.
     *
     * @param codigo código del artículo.
     * @param cantidad cantidad pedida.
     * @param promesa indica si se promete entregar lo que falte.
     * @return identificador del pedido.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private long crearPedido(String codigo, int cantidad, boolean promesa) {
        return pedidoService.crear(new PedidoService.Solicitud(cliente.getClienteId(), vendedor.getEmpleadoId(), null,
                LocalDate.now().plusDays(2),
                List.of(new PedidoService.Solicitud.Linea(codigo, cantidad, promesa)))).pedido().getPedidoId();
    }

    /**
     * Envía las nuevas líneas de un pedido.
     *
     * @param pedidoId identificador del pedido.
     * @param lineas arreglo JSON de líneas.
     * @return respuesta para comprobar su contenido.
     * @throws Exception si falla la petición simulada.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private ResultActions enviarLineas(long pedidoId, String lineas) throws Exception {
        return mockMvc.perform(put("/api/pedidos/{id}/lineas", pedidoId)
                .contentType(MediaType.APPLICATION_JSON).content("{\"lineas\": " + lineas + "}"));
    }

    /**
     * Lee el pedido directamente de la base, sin los objetos en memoria.
     *
     * @param pedidoId identificador del pedido.
     * @return pedido y líneas guardados.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private PedidoService.Resultado consultarPedidoGuardado(long pedidoId) {
        entityManager.flush();
        entityManager.clear();
        return pedidoService.obtener(pedidoId);
    }

    /**
     * Agrega un artículo, cambia una cantidad y luego quita un artículo; recalcula y no mueve inventario.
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
    void guardaLasLineasYRecalculaElTotal() throws Exception {
        long pedidoId = crearPedido("ART-001", 2, false);

        enviarLineas(pedidoId, """
                [{"codigo": "ART-001", "cantidad": 3, "promesa": false},
                 {"codigo": "ART-003", "cantidad": 10, "promesa": false}]""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pedido.estado").value("PENDIENTE"))
                .andExpect(jsonPath("$.pedido.subtotal").value(400.00))
                .andExpect(jsonPath("$.pedido.iva").value(64.00))
                .andExpect(jsonPath("$.pedido.total").value(464.00))
                .andExpect(jsonPath("$.detalles.length()").value(2));
        enviarLineas(pedidoId, """
                [{"codigo": "ART-003", "cantidad": 10, "promesa": false}]""").andExpect(status().isOk());

        PedidoService.Resultado guardado = consultarPedidoGuardado(pedidoId);
        assertEquals(new BigDecimal("116.00"), guardado.pedido().getTotal());
        assertEquals(1, guardado.detalles().size());
        assertEquals("ART-003", guardado.detalles().get(0).getCodigo());
        assertEquals(50, inventario.buscarPorCodigo("ART-001").orElseThrow().existencias());
        assertEquals(200, inventario.buscarPorCodigo("ART-003").orElseThrow().existencias());
    }

    /**
     * Si se excede el crédito, contando el saldo de facturas anteriores, el pedido queda como estaba.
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
    void conservaElPedidoCuandoSeExcedeElCredito() throws Exception {
        long facturadoId = crearPedido("ART-001", 5, false);
        pedidoService.entregar(facturadoId);
        facturacionService.facturarPedido(facturadoId, null);
        long pedidoId = crearPedido("ART-001", 2, false);
        PedidoService.Resultado anterior = consultarPedidoGuardado(pedidoId);

        enviarLineas(pedidoId, """
                [{"codigo": "ART-001", "cantidad": 4, "promesa": false}]""")
                .andExpect(status().isUnprocessableContent());

        assertEquals(anterior, consultarPedidoGuardado(pedidoId));
    }

    /**
     * Rechaza modificar pedidos cancelados, entregados o facturados.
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
    void rechazaPedidosQueNoEstanPendientes() throws Exception {
        String lineas = """
                [{"codigo": "ART-001", "cantidad": 1, "promesa": false}]""";
        long canceladoId = crearPedido("ART-001", 2, false);
        pedidoService.cancelar(canceladoId);
        enviarLineas(canceladoId, lineas).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.mensaje")
                        .value("Solo se modifican pedidos pendientes (estado actual: CANCELADO)"));

        long entregadoId = crearPedido("ART-001", 2, false);
        pedidoService.entregar(entregadoId);
        enviarLineas(entregadoId, lineas).andExpect(status().isUnprocessableContent());
        facturacionService.facturarPedido(entregadoId, null);
        enviarLineas(entregadoId, lineas).andExpect(status().isUnprocessableContent());
    }

    /**
     * Un pedido con entrega parcial se reduce a lo entregado, pasa a ENTREGADO y se factura con el nuevo total.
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
    void ajustaUnaEntregaParcialYPermiteFacturarla() throws Exception {
        long pedidoId = crearPedido("ART-002", 5, true);
        pedidoService.entregar(pedidoId);

        enviarLineas(pedidoId, """
                [{"codigo": "ART-002", "cantidad": 2, "promesa": false}]""")
                .andExpect(status().isUnprocessableContent());
        enviarLineas(pedidoId, """
                [{"codigo": "ART-002", "cantidad": 3, "promesa": false}]""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pedido.estado").value("ENTREGADO"))
                .andExpect(jsonPath("$.detalles[0].cantidadPendiente").value(0));

        Factura factura = facturacionService.facturarPedido(pedidoId, null);
        assertEquals(new BigDecimal("87.00"), factura.getTotal());
    }

    /**
     * Responde 404 si no existe el pedido o el artículo, 422 sin líneas y 400 si el JSON no es legible.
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
    void informaLasPeticionesInvalidas() throws Exception {
        long pedidoId = crearPedido("ART-001", 2, false);

        enviarLineas(999999L, """
                [{"codigo": "ART-001", "cantidad": 1, "promesa": false}]""").andExpect(status().isNotFound());
        enviarLineas(pedidoId, """
                [{"codigo": "NO-EXISTE", "cantidad": 1, "promesa": false}]""").andExpect(status().isNotFound());
        enviarLineas(pedidoId, "[]").andExpect(status().isUnprocessableContent());
        enviarLineas(pedidoId, """
                [{"codigo": "ART-001", "cantidad": "abc", "promesa": false}]""").andExpect(status().isBadRequest());
    }
}
