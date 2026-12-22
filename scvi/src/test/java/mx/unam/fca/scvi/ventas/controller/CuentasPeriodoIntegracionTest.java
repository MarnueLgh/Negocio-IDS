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
import mx.unam.fca.scvi.ventas.model.CuentaPorCobrar;
import mx.unam.fca.scvi.ventas.model.Empleado;
import mx.unam.fca.scvi.ventas.model.FormaPago;
import mx.unam.fca.scvi.ventas.model.Zona;
import mx.unam.fca.scvi.ventas.service.CuentaPorCobrarService;
import mx.unam.fca.scvi.ventas.service.FacturacionService;
import mx.unam.fca.scvi.ventas.service.PedidoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Pruebas de integración de V-19 (cuentas por cobrar en un periodo) desde la API REST hasta la base H2 en memoria.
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
class CuentasPeriodoIntegracionTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private PedidoService pedidoService;
    @Autowired
    private FacturacionService facturacionService;
    @Autowired
    private CuentaPorCobrarService cuentaService;
    @Autowired
    private PruebaDatos datos;
    @Autowired
    private EntityManager entityManager;

    private Cliente cliente;
    private Empleado vendedor;

    /**
     * Registra el cliente con crédito y el vendedor de los pedidos.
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
     * Factura a crédito un pedido de 232.00 y fija la fecha en que se generó su cuenta.
     *
     * @param fecha fecha de la cuenta (AAAA-MM-DD).
     * @return cuenta por cobrar generada.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private CuentaPorCobrar crearCuenta(String fecha) {
        long pedidoId = pedidoService.crear(new PedidoService.Solicitud(cliente.getClienteId(),
                vendedor.getEmpleadoId(), null, LocalDate.now().plusDays(1),
                List.of(new PedidoService.Solicitud.Linea("ART-001", 2, false)))).pedido().getPedidoId();
        pedidoService.entregar(pedidoId);
        long facturaId = facturacionService.facturarPedido(pedidoId, null).getFacturaId();
        CuentaPorCobrar cuenta = facturacionService.obtener(facturaId).cuenta();
        cuenta.setFechaCuenta(LocalDate.parse(fecha));
        entityManager.flush();
        return cuenta;
    }

    /**
     * Consulta el reporte de marzo de 2026.
     *
     * @return respuesta para comprobar su contenido.
     * @throws Exception si falla la petición simulada.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private ResultActions consultarMarzo() throws Exception {
        return mockMvc.perform(get("/api/reportes/cxc/periodo").param("desde", "2026-03-01")
                .param("hasta", "2026-03-31"));
    }

    /**
     * Incluye los extremos del periodo, descuenta abonos y omite cuentas de otras fechas, liquidadas o canceladas.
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
    void muestraLasFacturasConSaldoYElTotalDelPeriodo() throws Exception {
        crearCuenta("2026-02-28");
        CuentaPorCobrar primerDia = crearCuenta("2026-03-01");
        CuentaPorCobrar ultimoDia = crearCuenta("2026-03-31");
        crearCuenta("2026-04-01");
        CuentaPorCobrar liquidada = crearCuenta("2026-03-15");
        CuentaPorCobrar cancelada = crearCuenta("2026-03-15");
        cuentaService.registrarPago(ultimoDia.getCuentaId(), new BigDecimal("100.50"), FormaPago.TRANSFERENCIA);
        cuentaService.registrarPago(liquidada.getCuentaId(), new BigDecimal("232.00"), FormaPago.TRANSFERENCIA);
        facturacionService.cancelar(cancelada.getFacturaId());

        consultarMarzo().andExpect(status().isOk())
                .andExpect(jsonPath("$.desde").value("2026-03-01"))
                .andExpect(jsonPath("$.hasta").value("2026-03-31"))
                .andExpect(jsonPath("$.totalPendiente").value(363.50))
                .andExpect(jsonPath("$.cuentas[*].facturaId", contains(primerDia.getFacturaId().intValue(),
                        ultimoDia.getFacturaId().intValue())))
                .andExpect(jsonPath("$.cuentas[*].importePendiente", contains(232.00, 131.50)));
    }

    /**
     * Indica con un mensaje que el periodo no tiene cuentas con saldo, aunque existan en otras fechas.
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
    void indicaCuandoNoHayCuentasEnElPeriodo() throws Exception {
        crearCuenta("2026-04-01");

        consultarMarzo().andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value(Reglas.SIN_DATOS));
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
        mockMvc.perform(get("/api/reportes/cxc/periodo").param("desde", "2026-03-31").param("hasta", "2026-03-01"))
                .andExpect(status().isUnprocessableContent());
        mockMvc.perform(get("/api/reportes/cxc/periodo").param("desde", "2026-03-01"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/reportes/cxc/periodo").param("desde", "marzo").param("hasta", "2026-03-31"))
                .andExpect(status().isBadRequest());
    }
}
