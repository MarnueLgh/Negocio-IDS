package mx.unam.fca.scvi.ventas.controller;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import mx.unam.fca.scvi.ventas.PruebaDatos;
import mx.unam.fca.scvi.ventas.PruebaIntegracion;
import mx.unam.fca.scvi.ventas.common.Reglas;
import mx.unam.fca.scvi.ventas.model.Cliente;
import mx.unam.fca.scvi.ventas.model.Empleado;
import mx.unam.fca.scvi.ventas.model.Factura;
import mx.unam.fca.scvi.ventas.model.FormaPago;
import mx.unam.fca.scvi.ventas.model.Zona;
import mx.unam.fca.scvi.ventas.service.CorteCajaService;
import mx.unam.fca.scvi.ventas.service.FacturacionService;
import mx.unam.fca.scvi.ventas.service.PedidoService;
import mx.unam.fca.scvi.ventas.service.VentaDirectaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Pruebas de integración de V-13 (facturación por cliente) desde la API REST hasta la base H2 en memoria.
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
class FacturacionClienteIntegracionTest {

    @Autowired
    private MockMvc mockMvc;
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

    private Cliente cliente;
    private Cliente otroCliente;
    private Empleado vendedor;

    /**
     * Registra dos clientes y un vendedor de la misma zona.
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
        otroCliente = datos.cliente(zona.getZonaId(), 30, "10000.00");
    }

    /**
     * Fija la fecha de una factura.
     *
     * @param factura factura registrada.
     * @param fecha fecha de facturación (AAAA-MM-DD).
     * @return la misma factura.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private Factura fechar(Factura factura, String fecha) {
        factura.setFechaFactura(LocalDate.parse(fecha));
        entityManager.flush();
        return factura;
    }

    /**
     * Factura un pedido de 232.00.
     *
     * @param comprador cliente del pedido.
     * @param fecha fecha de facturación (AAAA-MM-DD).
     * @return factura emitida.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private Factura facturarPedido(Cliente comprador, String fecha) {
        long pedidoId = pedidoService.crear(new PedidoService.Solicitud(comprador.getClienteId(),
                vendedor.getEmpleadoId(), null, LocalDate.now().plusDays(1),
                List.of(new PedidoService.Solicitud.Linea("ART-001", 2, false)))).pedido().getPedidoId();
        pedidoService.entregar(pedidoId);
        return fechar(facturacionService.facturarPedido(pedidoId, null), fecha);
    }

    /**
     * Factura al cliente una venta directa de 116.00.
     *
     * @param fecha fecha de facturación (AAAA-MM-DD).
     * @return factura emitida.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private Factura facturarVentaDirecta(String fecha) {
        Empleado cajero = datos.cajero();
        corteService.abrir(cajero.getEmpleadoId(), 81, BigDecimal.ZERO);
        long ventaId = ventaService.registrar(new VentaDirectaService.Solicitud(cajero.getEmpleadoId(),
                List.of(new VentaDirectaService.Solicitud.Linea("ART-001", 1)), FormaPago.TARJETA, null,
                cliente.getClienteId(), true)).venta().getVentaId();
        return fechar(facturacionService.facturaDeVenta(ventaId).orElseThrow(), fecha);
    }

    /**
     * Consulta la facturación de un cliente.
     *
     * @param clienteId identificador del cliente.
     * @param desde primer día del periodo.
     * @param hasta último día del periodo.
     * @return respuesta para comprobar su contenido.
     * @throws Exception si falla la petición simulada.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private ResultActions consultar(long clienteId, String desde, String hasta) throws Exception {
        return mockMvc.perform(get("/api/reportes/facturacion/clientes/{id}", clienteId)
                .param("desde", desde).param("hasta", hasta));
    }

    /**
     * Suma pedidos y ventas directas del cliente, con los extremos del periodo, y omite facturas canceladas, de otras
     * fechas y de otros clientes.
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
    void muestraElTotalYLasFacturasDelCliente() throws Exception {
        facturarPedido(cliente, "2026-02-28");
        Factura ultimoDia = facturarPedido(cliente, "2026-03-31");
        Factura primerDia = facturarVentaDirecta("2026-03-01");
        facturarPedido(cliente, "2026-04-01");
        facturarPedido(otroCliente, "2026-03-15");
        facturacionService.cancelar(facturarPedido(cliente, "2026-03-15").getFacturaId());

        consultar(cliente.getClienteId(), "2026-03-01", "2026-03-31").andExpect(status().isOk())
                .andExpect(jsonPath("$.clienteId").value(cliente.getClienteId()))
                .andExpect(jsonPath("$.cliente").value(cliente.getNombre()))
                .andExpect(jsonPath("$.desde").value("2026-03-01"))
                .andExpect(jsonPath("$.hasta").value("2026-03-31"))
                .andExpect(jsonPath("$.totalFacturado").value(348.00))
                .andExpect(jsonPath("$.facturas[*].facturaId", contains(primerDia.getFacturaId().intValue(),
                        ultimoDia.getFacturaId().intValue())))
                .andExpect(jsonPath("$.facturas[*].total", contains(116.00, 232.00)));
    }

    /**
     * Indica con mensajes distintos que el cliente no tiene facturación o que no existe.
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
    void indicaCuandoNoHayFacturacionOElClienteNoExiste() throws Exception {
        facturarPedido(otroCliente, "2026-03-15");

        consultar(cliente.getClienteId(), "2026-03-01", "2026-03-31").andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje")
                        .value("El cliente " + cliente.getNombre() + " no tiene facturación en el periodo"));
        consultar(999999L, "2026-03-01", "2026-03-31").andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value(Reglas.ID_INEXISTENTE));
    }

    /**
     * Responde 422 si el periodo está invertido y 400 si falta una fecha o no se puede leer.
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
    void informaLosPeriodosInvalidos() throws Exception {
        consultar(cliente.getClienteId(), "2026-03-31", "2026-03-01").andExpect(status().isUnprocessableContent());
        consultar(cliente.getClienteId(), "marzo", "2026-03-31").andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/reportes/facturacion/clientes/{id}", cliente.getClienteId())
                .param("desde", "2026-03-01")).andExpect(status().isBadRequest());
    }
}
