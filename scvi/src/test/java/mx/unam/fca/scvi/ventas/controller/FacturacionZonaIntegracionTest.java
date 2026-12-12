package mx.unam.fca.scvi.ventas.controller;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.util.List;
import mx.unam.fca.scvi.ventas.PruebaDatos;
import mx.unam.fca.scvi.ventas.PruebaIntegracion;
import mx.unam.fca.scvi.ventas.common.Reglas;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Pruebas de integración de V-17 (facturación por zona) desde la API REST hasta la base H2 en memoria.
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
class FacturacionZonaIntegracionTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private PedidoService pedidoService;
    @Autowired
    private FacturacionService facturacionService;
    @Autowired
    private PruebaDatos datos;
    @Autowired
    private EntityManager entityManager;

    private Zona zona;
    private Cliente cliente;
    private Cliente vecino;
    private Cliente foraneo;
    private Empleado vendedor;
    private Empleado vendedorForaneo;

    /**
     * Registra dos clientes en la zona consultada y uno en otra zona, con un vendedor en cada zona.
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
        Zona otraZona = datos.zona();
        cliente = datos.cliente(zona.getZonaId(), 30, "10000.00");
        vecino = datos.cliente(zona.getZonaId(), 30, "10000.00");
        foraneo = datos.cliente(otraZona.getZonaId(), 30, "10000.00");
        vendedor = datos.vendedor(zona.getZonaId(), "3.00");
        vendedorForaneo = datos.vendedor(otraZona.getZonaId(), "3.00");
    }

    /**
     * Factura un pedido de ART-001, a 116.00 por unidad con IVA, con el vendedor de la zona del cliente.
     *
     * @param comprador cliente del pedido.
     * @param cantidad unidades vendidas.
     * @param fecha fecha de facturación (AAAA-MM-DD).
     * @return factura emitida.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private Factura facturarPedido(Cliente comprador, int cantidad, String fecha) {
        Empleado responsable = comprador == foraneo ? vendedorForaneo : vendedor;
        long pedidoId = pedidoService.crear(new PedidoService.Solicitud(comprador.getClienteId(),
                responsable.getEmpleadoId(), null, LocalDate.now().plusDays(1),
                List.of(new PedidoService.Solicitud.Linea("ART-001", cantidad, false)))).pedido().getPedidoId();
        pedidoService.entregar(pedidoId);
        Factura factura = facturacionService.facturarPedido(pedidoId, null);
        factura.setFechaFactura(LocalDate.parse(fecha));
        entityManager.flush();
        return factura;
    }

    /**
     * Consulta la facturación de una zona.
     *
     * @param zonaId identificador de la zona.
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
    private ResultActions consultar(long zonaId, String desde, String hasta) throws Exception {
        return mockMvc.perform(get("/api/reportes/facturacion/zonas/{id}", zonaId)
                .param("desde", desde).param("hasta", hasta));
    }

    /**
     * Suma las facturas de los clientes de la zona, con los extremos del periodo, y coincide con el resumen general.
     * Omite facturas canceladas, de otras fechas y de otras zonas.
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
    void muestraElTotalYLasFacturasDeLaZona() throws Exception {
        facturarPedido(cliente, 1, "2026-02-28");
        Factura ultimoDia = facturarPedido(cliente, 2, "2026-03-31");
        Factura primerDia = facturarPedido(vecino, 1, "2026-03-01");
        facturarPedido(cliente, 1, "2026-04-01");
        facturarPedido(foraneo, 1, "2026-03-15");
        facturacionService.cancelar(facturarPedido(cliente, 1, "2026-03-15").getFacturaId());

        consultar(zona.getZonaId(), "2026-03-01", "2026-03-31").andExpect(status().isOk())
                .andExpect(jsonPath("$.zonaId").value(zona.getZonaId()))
                .andExpect(jsonPath("$.zona").value(zona.getNombre()))
                .andExpect(jsonPath("$.desde").value("2026-03-01"))
                .andExpect(jsonPath("$.hasta").value("2026-03-31"))
                .andExpect(jsonPath("$.totalFacturado").value(348.00))
                .andExpect(jsonPath("$.facturas[*].facturaId", contains(primerDia.getFacturaId().intValue(),
                        ultimoDia.getFacturaId().intValue())))
                .andExpect(jsonPath("$.facturas[*].total", contains(116.00, 232.00)));
        mockMvc.perform(get("/api/reportes/facturacion/zonas").param("desde", "2026-03-01")
                        .param("hasta", "2026-03-31")).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.zonaId == " + zona.getZonaId() + ")].total", contains(348.00)));
    }

    /**
     * Indica con mensajes distintos que la zona no tiene facturación o que no existe.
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
    void indicaCuandoNoHayFacturacionOLaZonaNoExiste() throws Exception {
        facturarPedido(foraneo, 1, "2026-03-15");

        consultar(zona.getZonaId(), "2026-03-01", "2026-03-31").andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje")
                        .value("La zona " + zona.getNombre() + " no tiene facturación en el periodo"));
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
        consultar(zona.getZonaId(), "2026-03-31", "2026-03-01").andExpect(status().isUnprocessableContent());
        consultar(zona.getZonaId(), "marzo", "2026-03-31").andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/reportes/facturacion/zonas/{id}", zona.getZonaId())
                .param("desde", "2026-03-01")).andExpect(status().isBadRequest());
    }
}
