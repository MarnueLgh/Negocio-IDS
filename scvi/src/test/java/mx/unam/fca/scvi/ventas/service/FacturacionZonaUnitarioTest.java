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
import mx.unam.fca.scvi.ventas.dao.ZonaDao;
import mx.unam.fca.scvi.ventas.integracion.InventarioGateway;
import mx.unam.fca.scvi.ventas.model.EstadoFactura;
import mx.unam.fca.scvi.ventas.model.Factura;
import mx.unam.fca.scvi.ventas.model.Zona;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Pruebas unitarias de ReporteFacturacionService para V-17 (facturación por zona), con los DAO simulados.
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
class FacturacionZonaUnitarioTest {

    private static final long ZONA_ID = 7L;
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
    @Mock
    private ZonaDao zonaDao;
    @InjectMocks
    private ReporteFacturacionService reporteService;

    /**
     * Simula que la zona existe.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private void prepararZona() {
        when(zonaDao.buscarPorId(ZONA_ID)).thenReturn(Optional.of(new Zona(ZONA_ID, "Norte", true)));
    }

    /**
     * Crea una factura emitida a un cliente de la zona.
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
                EstadoFactura.EMITIDA, null, facturaId, 5L, 4L, null);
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
    void sumaLasFacturasDeLaZona() {
        prepararZona();
        List<Factura> facturas = List.of(crearFactura(1L, "116.00"), crearFactura(2L, "250.55"));
        when(reporteDao.listarFacturasDeZona(ZONA_ID, DESDE, HASTA)).thenReturn(facturas);

        assertEquals(new ResumenFacturacionZona(ZONA_ID, "Norte", DESDE, HASTA, new BigDecimal("366.55"), facturas),
                reporteService.consultarFacturacionDeZona(ZONA_ID, DESDE, HASTA));
    }

    /**
     * Una zona sin facturación se informa con un mensaje distinto al de una zona inexistente.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void distingueALaZonaSinFacturacionDeLaInexistente() {
        assertEquals(Reglas.ID_INEXISTENTE, assertThrows(NoEncontradoException.class,
                () -> reporteService.consultarFacturacionDeZona(99L, DESDE, HASTA)).getMessage());

        prepararZona();
        when(reporteDao.listarFacturasDeZona(ZONA_ID, DESDE, HASTA)).thenReturn(List.of());
        assertEquals("La zona Norte no tiene facturación en el periodo", assertThrows(NoEncontradoException.class,
                () -> reporteService.consultarFacturacionDeZona(ZONA_ID, DESDE, HASTA)).getMessage());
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
                () -> reporteService.consultarFacturacionDeZona(ZONA_ID, HASTA, DESDE));
        assertThrows(ReglaNegocioException.class,
                () -> reporteService.consultarFacturacionDeZona(ZONA_ID, null, HASTA));
        verifyNoInteractions(zonaDao, reporteDao);
    }
}
