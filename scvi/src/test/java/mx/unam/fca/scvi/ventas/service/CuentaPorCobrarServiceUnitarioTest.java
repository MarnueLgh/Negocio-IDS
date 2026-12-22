package mx.unam.fca.scvi.ventas.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import mx.unam.fca.scvi.ventas.common.NoEncontradoException;
import mx.unam.fca.scvi.ventas.common.ReglaNegocioException;
import mx.unam.fca.scvi.ventas.dao.ClienteDao;
import mx.unam.fca.scvi.ventas.dao.CuentaPorCobrarDao;
import mx.unam.fca.scvi.ventas.model.CuentaPorCobrar;
import mx.unam.fca.scvi.ventas.model.EstadoCuenta;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Pruebas unitarias de CuentaPorCobrarService para V-19 (cuentas por cobrar en un periodo), con los DAO simulados.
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
class CuentaPorCobrarServiceUnitarioTest {

    private static final LocalDate DESDE = LocalDate.of(2026, 3, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 3, 31);

    @Mock
    private CuentaPorCobrarDao cuentaDao;
    @Mock
    private ClienteDao clienteDao;
    @InjectMocks
    private CuentaPorCobrarService cuentaService;

    /**
     * Crea una cuenta de 1000.00 con el saldo indicado.
     *
     * @param cuentaId identificador de la cuenta y de su factura.
     * @param estado estado de la cuenta.
     * @param importePendiente saldo por cobrar.
     * @return cuenta por cobrar.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private CuentaPorCobrar crearCuenta(long cuentaId, EstadoCuenta estado, String importePendiente) {
        return new CuentaPorCobrar(cuentaId, DESDE, DESDE, HASTA, estado, new BigDecimal("1000.00"),
                new BigDecimal(importePendiente), cuentaId, 1L);
    }

    /**
     * El total suma el saldo pendiente de cada cuenta y no su importe original.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void acumulaElSaldoPendienteDelPeriodo() {
        List<CuentaPorCobrar> cuentas = List.of(crearCuenta(1L, EstadoCuenta.PENDIENTE, "1000.00"),
                crearCuenta(2L, EstadoCuenta.PARCIAL, "250.55"));
        when(cuentaDao.listarPorPeriodo(DESDE, HASTA)).thenReturn(cuentas);

        assertEquals(new CuentaPorCobrarService.CuentasPeriodo(DESDE, HASTA, new BigDecimal("1250.55"), cuentas),
                cuentaService.porPeriodo(DESDE, HASTA));
    }

    /**
     * Un periodo sin cuentas con saldo se informa en lugar de devolver un total en cero.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void avisaCuandoNoHayCuentasEnElPeriodo() {
        when(cuentaDao.listarPorPeriodo(DESDE, HASTA)).thenReturn(List.of());

        assertThrows(NoEncontradoException.class, () -> cuentaService.porPeriodo(DESDE, HASTA));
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
        assertThrows(ReglaNegocioException.class, () -> cuentaService.porPeriodo(HASTA, DESDE));
        assertThrows(ReglaNegocioException.class, () -> cuentaService.porPeriodo(null, HASTA));
        assertThrows(ReglaNegocioException.class, () -> cuentaService.porPeriodo(DESDE, null));
        verifyNoInteractions(cuentaDao);
    }
}
