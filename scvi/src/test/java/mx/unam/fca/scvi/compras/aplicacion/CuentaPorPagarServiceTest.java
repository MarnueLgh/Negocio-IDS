package mx.unam.fca.scvi.compras.aplicacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import mx.unam.fca.scvi.compras.dominio.Compra;
import mx.unam.fca.scvi.compras.dominio.CuentaPorPagar;
import mx.unam.fca.scvi.compras.dominio.EstadoCompra;
import mx.unam.fca.scvi.compras.dominio.EstadoCuentaPorPagar;
import mx.unam.fca.scvi.compras.dominio.Proveedor;
import mx.unam.fca.scvi.compras.infraestructura.CuentaPorPagarDao;
import mx.unam.fca.scvi.ventas.common.NoEncontradoException;
import mx.unam.fca.scvi.ventas.common.ReglaNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Pruebas unitarias de CuentaPorPagarService (COM-19, COM-20 y COM-25 a COM-30). Se simulan el DAO de
 * cuentas y el servicio de proveedores con Mockito.
 *
 * Subsistema: Compras.
 *
 * @author Álvarez Aguilar Saúl Antonio Equipo 2
 * @author Pérez Flores Roberto Carlos Equipo 2
 * @author Pérez Muñoz Diego Equipo 2
 *
 * Fecha creación: 15-12-2026
 *
 * Fecha modificación: 15-12-2026
 *
 * Contacto en caso de fallos: Diego_prmz
 */
@ExtendWith(MockitoExtension.class)
class CuentaPorPagarServiceTest {

    private static final LocalDate FECHA_COMPRA = LocalDate.of(2026, 12, 1);

    @Mock
    private CuentaPorPagarDao cuentaDao;

    @Mock
    private ProveedorService proveedorService;

    @InjectMocks
    private CuentaPorPagarService cuentaService;

    private Proveedor proveedor(int diasCredito, int parcialidades, boolean cobraIntereses, String tasa) {
        return new Proveedor(1L, "Ferretera del Centro", "Domicilio", "5512345678", "FCE010203AB1", "Ana",
                "BBVA", "0123456789", BigDecimal.ZERO, diasCredito, cobraIntereses, new BigDecimal(tasa),
                parcialidades, true, null, null);
    }

    private Compra compra(String total) {
        return new Compra(20L, 10L, 1L, "F-1", FECHA_COMPRA, FECHA_COMPRA, FECHA_COMPRA, new BigDecimal(total),
                EstadoCompra.REGISTRADA, 7L, null, null, null);
    }

    private CuentaPorPagar cuenta(long id, int parcialidad, String original, String pagado,
                                  EstadoCuentaPorPagar estado, LocalDate fechaLimite) {
        return new CuentaPorPagar(id, 1L, 20L, parcialidad, 2, FECHA_COMPRA, fechaLimite, new BigDecimal(original),
                BigDecimal.ZERO, new BigDecimal(pagado), BigDecimal.ZERO, BigDecimal.ZERO, estado, false,
                null, null, null);
    }

    @Test
    void generar_tresParcialidades_laUltimaAbsorbeLosCentavos() {
        // Dado un proveedor con 30 días de crédito en 3 parcialidades y una compra de $100.00
        when(cuentaDao.insertarCuenta(any())).thenAnswer(i -> i.getArgument(0));

        // Cuando se generan las cuentas
        List<CuentaPorPagar> cuentas = cuentaService.generar(compra("100.00"), proveedor(30, 3, false, "0"));

        // Entonces suman exactamente el total y vencen cada 30 días
        assertEquals(3, cuentas.size());
        assertEquals(new BigDecimal("33.33"), cuentas.get(0).getMontoOriginal());
        assertEquals(new BigDecimal("33.34"), cuentas.get(2).getMontoOriginal());
        assertEquals(FECHA_COMPRA.plusDays(90), cuentas.get(2).getFechaLimite());
    }

    @Test
    void generar_proveedorSinCredito_generaUnaSolaCuenta() {
        when(cuentaDao.insertarCuenta(any())).thenAnswer(i -> i.getArgument(0));

        List<CuentaPorPagar> cuentas = cuentaService.generar(compra("100.00"), proveedor(0, 6, false, "0"));

        assertEquals(1, cuentas.size());
        assertEquals(FECHA_COMPRA, cuentas.get(0).getFechaLimite());
    }

    @Test
    void generar_totalMenorAlNumeroDeParcialidades_lanzaReglaNegocio() {
        assertThrows(ReglaNegocioException.class,
                () -> cuentaService.generar(compra("0.02"), proveedor(30, 3, false, "0")));
        verify(cuentaDao, never()).insertarCuenta(any());
    }

    @Test
    void cancelar_conPagoParcial_cancelaSoloElSaldo() {
        CuentaPorPagar parcial = cuenta(5L, 1, "100.00", "40.00", EstadoCuentaPorPagar.PARCIAL, FECHA_COMPRA);
        when(cuentaDao.buscarParaActualizar(5L)).thenReturn(Optional.of(parcial));

        cuentaService.cancelar(5L, 7L, "Acuerdo con el proveedor");

        assertEquals(EstadoCuentaPorPagar.CANCELADA, parcial.getEstado());
        assertEquals(new BigDecimal("60.00"), parcial.getMontoCancelado());
        assertEquals(new BigDecimal("40.00"), parcial.getMontoPagado());
        assertEquals(0, parcial.getSaldo().signum());
        verify(cuentaDao).guardarCambios();
    }

    @Test
    void cancelar_cuentaPagada_lanzaReglaNegocio() {
        when(cuentaDao.buscarParaActualizar(5L)).thenReturn(Optional.of(
                cuenta(5L, 1, "100.00", "100.00", EstadoCuentaPorPagar.PAGADA, FECHA_COMPRA)));

        assertThrows(ReglaNegocioException.class, () -> cuentaService.cancelar(5L, 7L, "Motivo"));
        verify(cuentaDao, never()).guardarCambios();
    }

    @Test
    void cancelar_cuentaInexistente_lanzaNoEncontrado() {
        when(cuentaDao.buscarParaActualizar(99L)).thenReturn(Optional.empty());

        assertThrows(NoEncontradoException.class, () -> cuentaService.cancelar(99L, 7L, "Motivo"));
    }

    @Test
    void aplicarDevolucion_mayorAlCapitalPendiente_regresaElSaldoAFavor() {
        // Dada una compra en 2 parcialidades de $50: la primera pagada y la segunda pendiente
        CuentaPorPagar pagada = cuenta(1L, 1, "50.00", "50.00", EstadoCuentaPorPagar.PAGADA, FECHA_COMPRA);
        CuentaPorPagar pendiente = cuenta(2L, 2, "50.00", "0.00", EstadoCuentaPorPagar.PENDIENTE, FECHA_COMPRA);
        when(cuentaDao.porCompra(20L)).thenReturn(List.of(pagada, pendiente));

        // Cuando se devuelven $70
        BigDecimal saldoAFavor = cuentaService.aplicarDevolucion(20L, new BigDecimal("70.00"), 7L, "Defecto");

        // Entonces la pendiente se cancela completa y quedan $20 a favor
        assertEquals(new BigDecimal("20.00"), saldoAFavor);
        assertEquals(EstadoCuentaPorPagar.CANCELADA, pendiente.getEstado());
        assertEquals(EstadoCuentaPorPagar.PAGADA, pagada.getEstado());
    }

    @Test
    void actualizarIntereses_cuentaVencida_acumulaElInteresEnLaSiguienteCuenta() {
        LocalDate hoy = LocalDate.of(2026, 12, 15);
        CuentaPorPagar vencida = cuenta(1L, 1, "100.00", "0.00", EstadoCuentaPorPagar.PENDIENTE, hoy.minusDays(1));
        CuentaPorPagar siguiente = cuenta(2L, 2, "100.00", "0.00", EstadoCuentaPorPagar.PENDIENTE, hoy.plusDays(29));
        when(cuentaDao.pendientes(null, null, null)).thenReturn(List.of(vencida, siguiente));
        when(proveedorService.obtener(1L)).thenReturn(proveedor(30, 2, true, "10"));

        cuentaService.actualizarIntereses(hoy);

        assertEquals(new BigDecimal("10.00"), siguiente.getInteresAcumulado());
        assertEquals(0, vencida.getInteresAcumulado().signum());
        assertTrue(vencida.isInteresGenerado());
        verify(cuentaDao).guardarCambios();
    }

    @Test
    void actualizarIntereses_proveedorQueNoCobraIntereses_noModificaLaCuenta() {
        LocalDate hoy = LocalDate.of(2026, 12, 15);
        CuentaPorPagar vencida = cuenta(1L, 1, "100.00", "0.00", EstadoCuentaPorPagar.PENDIENTE, hoy.minusDays(1));
        when(cuentaDao.pendientes(null, null, null)).thenReturn(List.of(vencida));
        when(proveedorService.obtener(1L)).thenReturn(proveedor(30, 1, false, "0"));

        cuentaService.actualizarIntereses(hoy);

        assertFalse(vencida.isInteresGenerado());
        verify(cuentaDao, never()).guardarCambios();
    }

    @Test
    void pendientes_periodoInvertido_lanzaReglaNegocio() {
        assertThrows(ReglaNegocioException.class, () -> cuentaService.pendientes(null, null,
                LocalDate.of(2026, 12, 31), LocalDate.of(2026, 12, 1)));
    }
}
