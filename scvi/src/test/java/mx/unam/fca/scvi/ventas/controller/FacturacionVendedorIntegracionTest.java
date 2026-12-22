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
import mx.unam.fca.scvi.ventas.model.TipoEmpleado;
import mx.unam.fca.scvi.ventas.model.Zona;
import mx.unam.fca.scvi.ventas.service.EmpleadoService;
import mx.unam.fca.scvi.ventas.service.FacturacionService;
import mx.unam.fca.scvi.ventas.service.PedidoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Pruebas de integración de V-14 (facturación por vendedor) desde la API REST hasta la base H2 en memoria.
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
class FacturacionVendedorIntegracionTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private PedidoService pedidoService;
    @Autowired
    private FacturacionService facturacionService;
    @Autowired
    private EmpleadoService empleadoService;
    @Autowired
    private PruebaDatos datos;
    @Autowired
    private EntityManager entityManager;

    private Cliente cliente;
    private Cliente otroCliente;
    private Empleado vendedor;
    private Empleado otroVendedor;

    /**
     * Registra dos vendedores y dos clientes de la misma zona.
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
        otroVendedor = datos.vendedor(zona.getZonaId(), "3.00");
        cliente = datos.cliente(zona.getZonaId(), 30, "10000.00");
        otroCliente = datos.cliente(zona.getZonaId(), 30, "10000.00");
    }

    /**
     * Factura un pedido de ART-001, a 116.00 por unidad con IVA.
     *
     * @param responsable vendedor del pedido.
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
    private Factura facturarPedido(Empleado responsable, Cliente comprador, int cantidad, String fecha) {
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
     * Consulta la facturación de un vendedor.
     *
     * @param vendedorId identificador del vendedor.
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
    private ResultActions consultar(long vendedorId, String desde, String hasta) throws Exception {
        return mockMvc.perform(get("/api/reportes/facturacion/vendedores/{id}", vendedorId)
                .param("desde", desde).param("hasta", hasta));
    }

    /**
     * Suma las facturas del vendedor a todos sus clientes, con los extremos del periodo, aunque esté dado de baja.
     * Omite facturas canceladas, de otras fechas y de otros vendedores.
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
    void muestraElTotalYLasFacturasDelVendedor() throws Exception {
        facturarPedido(vendedor, cliente, 1, "2026-02-28");
        Factura ultimoDia = facturarPedido(vendedor, cliente, 2, "2026-03-31");
        Factura primerDia = facturarPedido(vendedor, otroCliente, 1, "2026-03-01");
        facturarPedido(vendedor, cliente, 1, "2026-04-01");
        facturarPedido(otroVendedor, cliente, 1, "2026-03-15");
        facturacionService.cancelar(facturarPedido(vendedor, cliente, 1, "2026-03-15").getFacturaId());
        empleadoService.baja(TipoEmpleado.VENDEDOR, vendedor.getEmpleadoId());

        consultar(vendedor.getEmpleadoId(), "2026-03-01", "2026-03-31").andExpect(status().isOk())
                .andExpect(jsonPath("$.vendedorId").value(vendedor.getEmpleadoId()))
                .andExpect(jsonPath("$.vendedor").value(vendedor.getNombre()))
                .andExpect(jsonPath("$.desde").value("2026-03-01"))
                .andExpect(jsonPath("$.hasta").value("2026-03-31"))
                .andExpect(jsonPath("$.totalFacturado").value(348.00))
                .andExpect(jsonPath("$.facturas[*].facturaId", contains(primerDia.getFacturaId().intValue(),
                        ultimoDia.getFacturaId().intValue())))
                .andExpect(jsonPath("$.facturas[*].total", contains(116.00, 232.00)));
    }

    /**
     * Indica que el vendedor no tiene facturación o que no existe; un cajero no cuenta como vendedor.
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
    void indicaCuandoNoHayFacturacionOElVendedorNoExiste() throws Exception {
        facturarPedido(otroVendedor, cliente, 1, "2026-03-15");

        consultar(vendedor.getEmpleadoId(), "2026-03-01", "2026-03-31").andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje")
                        .value("El vendedor " + vendedor.getNombre() + " no tiene facturación en el periodo"));
        for (long vendedorId : List.of(999999L, datos.cajero().getEmpleadoId())) {
            consultar(vendedorId, "2026-03-01", "2026-03-31").andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.mensaje").value(Reglas.ID_INEXISTENTE));
        }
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
        consultar(vendedor.getEmpleadoId(), "2026-03-31", "2026-03-01").andExpect(status().isUnprocessableContent());
        consultar(vendedor.getEmpleadoId(), "marzo", "2026-03-31").andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/reportes/facturacion/vendedores/{id}", vendedor.getEmpleadoId())
                .param("desde", "2026-03-01")).andExpect(status().isBadRequest());
    }
}
