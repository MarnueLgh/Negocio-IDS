package mx.unam.fca.scvi.ventas.controller;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.List;
import mx.unam.fca.scvi.ventas.PruebaDatos;
import mx.unam.fca.scvi.ventas.PruebaIntegracion;
import mx.unam.fca.scvi.ventas.integracion.InventarioGateway;
import mx.unam.fca.scvi.ventas.model.Cliente;
import mx.unam.fca.scvi.ventas.model.CorteCaja;
import mx.unam.fca.scvi.ventas.model.Empleado;
import mx.unam.fca.scvi.ventas.model.Factura;
import mx.unam.fca.scvi.ventas.model.FormaPago;
import mx.unam.fca.scvi.ventas.service.CorteCajaService;
import mx.unam.fca.scvi.ventas.service.FacturacionService;
import mx.unam.fca.scvi.ventas.service.VentaDirectaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Pruebas de integración de V-07 (caja de ventas directas) desde la API REST hasta la base H2 en memoria.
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
class CajaVentasDirectasIntegracionTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private CorteCajaService corteService;
    @Autowired
    private VentaDirectaService ventaService;
    @Autowired
    private FacturacionService facturacionService;
    @Autowired
    private InventarioGateway inventario;
    @Autowired
    private PruebaDatos datos;
    @Autowired
    private EntityManager entityManager;

    private Empleado cajero;

    /**
     * Registra el cajero de las pruebas.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @BeforeEach
    void prepararCajero() {
        cajero = datos.cajero();
    }

    /**
     * Envía una petición POST con cuerpo JSON.
     *
     * @param ruta ruta de la API.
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
    private ResultActions enviar(String ruta, String cuerpo) throws Exception {
        return mockMvc.perform(post(ruta).contentType(MediaType.APPLICATION_JSON).content(cuerpo));
    }

    /**
     * Vende una unidad de ART-001 (116.00 con IVA).
     *
     * @param formaPago forma de pago.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private void venderUnaUnidad(FormaPago formaPago) {
        ventaService.registrar(new VentaDirectaService.Solicitud(cajero.getEmpleadoId(),
                List.of(new VentaDirectaService.Solicitud.Linea("ART-001", 1)), formaPago,
                new BigDecimal("116.00"), null, false));
    }

    /**
     * La caja registra el fondo inicial, incluso de cero, y empieza sin ventas.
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
    void abreLaCajaConSusVentasEnCero() throws Exception {
        enviar("/api/cortes-caja", "{\"cajeroId\": %d, \"cajaId\": 71, \"importeInicial\": 0}"
                .formatted(cajero.getEmpleadoId()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("ABIERTA"))
                .andExpect(jsonPath("$.importeInicial").value(0))
                .andExpect(jsonPath("$.totalVentas").value(0))
                .andExpect(jsonPath("$.importeVentas").value(0));
    }

    /**
     * Surte lo disponible, informa lo pendiente en la respuesta y el ticket, y rechaza si está agotado.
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
    void surteLoDisponibleYDejaElRestoPendiente() throws Exception {
        corteService.abrir(cajero.getEmpleadoId(), 72, BigDecimal.ZERO);
        String solicitud = """
                {"cajeroId": %d, "formaPago": "TARJETA", "solicitaFactura": false,
                 "lineas": [{"codigo": "ART-002", "cantidad": 5}]}""".formatted(cajero.getEmpleadoId());

        enviar("/api/ventas-directas", solicitud).andExpect(status().isCreated())
                .andExpect(jsonPath("$.venta.total").value(87.00))
                .andExpect(jsonPath("$.detalles[0].cantidad").value(3))
                .andExpect(jsonPath("$.detalles[0].cantidadPendiente").value(2))
                .andExpect(jsonPath("$.ticket", containsString("Pendiente sin cobro: 2 x Caja de pilas AA")));
        assertEquals(0, inventario.buscarPorCodigo("ART-002").orElseThrow().existencias());
        enviar("/api/ventas-directas", solicitud).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.mensaje")
                        .value("No hay existencias de ninguno de los artículos solicitados"));
    }

    /**
     * La factura de una venta con un artículo agotado incluye solo lo que se surtió y cobró.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void facturaSoloLoSurtido() {
        Cliente cliente = datos.cliente(datos.zona().getZonaId(), 0, "0.00");
        corteService.abrir(cajero.getEmpleadoId(), 73, BigDecimal.ZERO);
        inventario.descontar(inventario.buscarPorCodigo("ART-002").orElseThrow().articuloId(), 3);

        VentaDirectaService.ResultadoVenta venta = ventaService.registrar(new VentaDirectaService.Solicitud(
                cajero.getEmpleadoId(), List.of(new VentaDirectaService.Solicitud.Linea("ART-001", 1),
                new VentaDirectaService.Solicitud.Linea("ART-002", 2)), FormaPago.TARJETA, null,
                cliente.getClienteId(), true));

        Factura factura = facturacionService.facturaDeVenta(venta.venta().getVentaId()).orElseThrow();
        assertEquals(new BigDecimal("116.00"), factura.getTotal());
        assertEquals(1, facturacionService.obtener(factura.getFacturaId()).detalles().size());
    }

    /**
     * El corte guarda cajero, fondo, importe de ventas y diferencia, y permite otro corte el mismo día desde cero.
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
    void registraVariosCortesEnElMismoDia() throws Exception {
        CorteCaja primero = corteService.abrir(cajero.getEmpleadoId(), 74, new BigDecimal("500.00"));
        venderUnaUnidad(FormaPago.EFECTIVO);
        venderUnaUnidad(FormaPago.TARJETA);
        enviar("/api/cortes-caja/" + primero.getCorteCajaId() + "/cerrar", "{\"importeFisico\": 600.00}")
                .andExpect(status().isOk());

        entityManager.clear();
        mockMvc.perform(get("/api/cortes-caja/{id}", primero.getCorteCajaId())).andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CERRADA"))
                .andExpect(jsonPath("$.cajeroId").value(cajero.getEmpleadoId()))
                .andExpect(jsonPath("$.importeInicial").value(500.00))
                .andExpect(jsonPath("$.totalVentas").value(2))
                .andExpect(jsonPath("$.importeVentas").value(232.00))
                .andExpect(jsonPath("$.importeEsperado").value(616.00))
                .andExpect(jsonPath("$.diferencia").value(-16.00));

        CorteCaja segundo = corteService.abrir(cajero.getEmpleadoId(), 74, BigDecimal.ZERO);
        venderUnaUnidad(FormaPago.EFECTIVO);
        enviar("/api/cortes-caja/" + segundo.getCorteCajaId() + "/cerrar", "{\"importeFisico\": 116.00}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalVentas").value(1))
                .andExpect(jsonPath("$.importeVentas").value(116.00))
                .andExpect(jsonPath("$.hayDiferencia").value(false));
    }
}
