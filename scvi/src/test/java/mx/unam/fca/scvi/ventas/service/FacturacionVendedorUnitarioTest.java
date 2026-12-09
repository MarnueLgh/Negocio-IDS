package mx.unam.fca.scvi.ventas.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import mx.unam.fca.scvi.ventas.common.NoEncontradoException;
import mx.unam.fca.scvi.ventas.common.ReglaNegocioException;
import mx.unam.fca.scvi.ventas.common.Reglas;
import mx.unam.fca.scvi.ventas.dao.ClienteDao;
import mx.unam.fca.scvi.ventas.dao.PedidoDao;
import mx.unam.fca.scvi.ventas.dao.ReporteFacturacionDao;
import mx.unam.fca.scvi.ventas.dao.VendedorDao;
import mx.unam.fca.scvi.ventas.integracion.InventarioGateway;
import mx.unam.fca.scvi.ventas.model.Empleado;
import mx.unam.fca.scvi.ventas.model.EstadoFactura;
import mx.unam.fca.scvi.ventas.model.Factura;
import mx.unam.fca.scvi.ventas.model.ResumenFacturacionVendedor;
import mx.unam.fca.scvi.ventas.model.TipoEmpleado;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Pruebas unitarias de ReporteFacturacionService para V-14 (facturación por vendedor), con los DAO simulados.
 *
 * Subsistema: Ventas.
 *
 * @author González Cruz Daniel Equipo 3
 *
 * Fecha creación: 08-12-2026
 *
 * Fecha modificación: 08-12-2026
 */
@ExtendWith(MockitoExtension.class)
class FacturacionVendedorUnitarioTest {

    private static final long VENDEDOR_ID = 7L;
    private static final LocalDate DESDE = LocalDate.of(2026, 3, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 3, 31);

    @Mock
    private PedidoDao pedidoDao;
    @Mock
    private ReporteFacturacionDao reporteDao;
    @Mock
    private ClienteDao clienteDao;
    @Mock
    private VendedorDao vendedorDao;
    @Mock
    private InventarioGateway inventario;
    @InjectMocks
    private ReporteFacturacionService reporteService;

    /**
     * Simula que el vendedor existe.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private void prepararVendedor() {
        when(vendedorDao.buscarPorId(VENDEDOR_ID)).thenReturn(Optional.of(new Empleado(VENDEDOR_ID, "Laura",
                "5511111111", "Calle 1", TipoEmpleado.VENDEDOR, BigDecimal.ONE, true, 3L)));
    }

    /**
     * Crea una factura emitida por el vendedor.
     *
     * @param facturaId identificador de la factura.
     * @param total importe total.
     * @return factura.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private Factura crearFactura(long facturaId, String total) {
        return new Factura(facturaId, DESDE, 0, DESDE, BigDecimal.ONE, BigDecimal.ONE, new BigDecimal(total),
                EstadoFactura.EMITIDA, null, facturaId, 4L, VENDEDOR_ID, null);
    }

    /**
     * El total es la suma de las facturas que se muestran.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void sumaLasFacturasDelVendedor() {
        prepararVendedor();
        List<Factura> facturas = List.of(crearFactura(1L, "116.00"), crearFactura(2L, "250.55"));
        when(reporteDao.listarFacturasDeVendedor(VENDEDOR_ID, DESDE, HASTA)).thenReturn(facturas);

        assertEquals(new ResumenFacturacionVendedor(VENDEDOR_ID, "Laura", DESDE, HASTA,
                        new BigDecimal("366.55"), facturas),
                reporteService.consultarFacturacionDeVendedor(VENDEDOR_ID, DESDE, HASTA));
    }

    /**
     * Un vendedor sin facturación se informa con un mensaje distinto al de un vendedor inexistente.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void distingueAlVendedorSinFacturacionDelInexistente() {
        assertEquals(Reglas.ID_INEXISTENTE, assertThrows(NoEncontradoException.class,
                () -> reporteService.consultarFacturacionDeVendedor(99L, DESDE, HASTA)).getMessage());

        prepararVendedor();
        when(reporteDao.listarFacturasDeVendedor(VENDEDOR_ID, DESDE, HASTA)).thenReturn(List.of());
        assertEquals("El vendedor Laura no tiene facturación en el periodo",
                assertThrows(NoEncontradoException.class, () -> reporteService.consultarFacturacionDeVendedor(
                        VENDEDOR_ID, DESDE, HASTA)).getMessage());
    }

    /**
     * Un periodo incompleto o invertido se rechaza sin consultar la base de datos.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void rechazaPeriodosInvalidos() {
        assertThrows(ReglaNegocioException.class,
                () -> reporteService.consultarFacturacionDeVendedor(VENDEDOR_ID, HASTA, DESDE));
        assertThrows(ReglaNegocioException.class,
                () -> reporteService.consultarFacturacionDeVendedor(VENDEDOR_ID, null, HASTA));
        verifyNoInteractions(vendedorDao, reporteDao);
    }
}
