package mx.unam.fca.scvi.ventas.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import mx.unam.fca.scvi.ventas.common.NoEncontradoException;
import mx.unam.fca.scvi.ventas.common.ReglaNegocioException;
import mx.unam.fca.scvi.ventas.dao.VendedorCajaDao;
import mx.unam.fca.scvi.ventas.dao.VendedorDao;
import mx.unam.fca.scvi.ventas.dao.ZonaDao;
import mx.unam.fca.scvi.ventas.model.Empleado;
import mx.unam.fca.scvi.ventas.model.TipoEmpleado;
import mx.unam.fca.scvi.ventas.model.Zona;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Pruebas unitarias de EmpleadoService para V-05 (varias zonas por vendedor), con los DAO simulados.
 * Las zonas 1 a 4 están activas, la 5 está inactiva y las demás no existen.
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
class EmpleadoServiceUnitarioTest {

    private static final long VENDEDOR_ID = 9L;

    @Mock
    private VendedorDao vendedorDao;
    @Mock
    private VendedorCajaDao cajeroDao;
    @Mock
    private ZonaDao zonaDao;
    @InjectMocks
    private EmpleadoService empleadoService;

    /**
     * Simula las zonas y un vendedor registrado con la zona 1 como principal y la 2 como adicional.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @BeforeEach
    void prepararDatos() {
        lenient().when(zonaDao.buscarPorId(anyLong())).thenAnswer(llamada -> {
            long zonaId = llamada.getArgument(0);
            return zonaId <= 5 ? Optional.of(new Zona(zonaId, "Zona " + zonaId, zonaId != 5)) : Optional.empty();
        });
        lenient().when(vendedorDao.buscarPorId(VENDEDOR_ID)).thenReturn(Optional.of(crearDatos(1L, 1L, 2L)));
        lenient().when(vendedorDao.insertar(any())).thenAnswer(llamada -> llamada.getArgument(0));
        lenient().when(cajeroDao.insertar(any())).thenAnswer(llamada -> llamada.getArgument(0));
    }

    /**
     * Crea los datos de un empleado.
     *
     * @param zonaId zona principal; puede ser nula.
     * @param zonaIds todas las zonas; nulo si no se indican.
     * @return datos del empleado.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private Empleado crearDatos(Long zonaId, Long... zonaIds) {
        return new Empleado(null, "Laura", "5511111111", "Calle 1", TipoEmpleado.VENDEDOR, BigDecimal.ONE, true,
                zonaId, zonaIds == null ? null : new LinkedHashSet<>(Arrays.asList(zonaIds)));
    }

    /**
     * Comprueba las zonas de un empleado.
     *
     * @param empleado empleado por comprobar.
     * @param zonaId zona principal esperada.
     * @param zonaIds todas las zonas esperadas.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private void comprobarZonas(Empleado empleado, Long zonaId, Long... zonaIds) {
        assertEquals(zonaId, empleado.getZonaId());
        assertEquals(Set.of(zonaIds), empleado.getZonaIds());
    }

    /**
     * Registra al vendedor con una o varias zonas; la principal siempre queda incluida.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void registraUnaOVariasZonas() {
        comprobarZonas(empleadoService.registrar(TipoEmpleado.VENDEDOR, crearDatos(1L, (Long[]) null)), 1L, 1L);
        comprobarZonas(empleadoService.registrar(TipoEmpleado.VENDEDOR, crearDatos(null, 2L, 1L)), 2L, 1L, 2L);
        comprobarZonas(empleadoService.registrar(TipoEmpleado.VENDEDOR, crearDatos(3L, 1L, 2L)), 3L, 1L, 2L, 3L);
    }

    /**
     * Al modificar sin lista de zonas se conservan las actuales; una zona principal nueva sustituye a la anterior.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void modificaLaZonaPrincipalSinPerderLasDemas() {
        comprobarZonas(modificar(crearDatos(null, (Long[]) null)), 1L, 1L, 2L);
        comprobarZonas(modificar(crearDatos(2L, (Long[]) null)), 2L, 1L, 2L);
        comprobarZonas(modificar(crearDatos(3L, (Long[]) null)), 3L, 2L, 3L);
    }

    /**
     * Al modificar con lista de zonas se reemplazan todas y la principal se conserva solo si sigue en la lista.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void modificaTodasLasZonas() {
        comprobarZonas(modificar(crearDatos(null, 4L, 1L)), 1L, 1L, 4L);
        comprobarZonas(modificar(crearDatos(null, 4L, 3L)), 4L, 3L, 4L);
    }

    /**
     * Modifica al vendedor registrado.
     *
     * @param datos datos nuevos.
     * @return vendedor modificado.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private Empleado modificar(Empleado datos) {
        return empleadoService.modificar(TipoEmpleado.VENDEDOR, VENDEDOR_ID, datos, null);
    }

    /**
     * Rechaza listas vacías, con valores nulos o con zonas inactivas o inexistentes, sin guardar nada.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void rechazaZonasInvalidas() {
        for (Empleado datos : new Empleado[] {crearDatos(null), crearDatos(1L, 1L, null), crearDatos(1L, 1L, 5L)}) {
            assertThrows(ReglaNegocioException.class, () -> empleadoService.registrar(TipoEmpleado.VENDEDOR, datos));
            assertThrows(ReglaNegocioException.class, () -> modificar(datos));
        }
        assertThrows(NoEncontradoException.class,
                () -> empleadoService.registrar(TipoEmpleado.VENDEDOR, crearDatos(1L, 1L, 99L)));
        verify(vendedorDao, never()).insertar(any());
        verify(vendedorDao, never()).modificar(any());
    }

    /**
     * Un cajero queda sin zonas aunque se envíen.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void cajeroNoTieneZonas() {
        Empleado cajero = empleadoService.registrar(TipoEmpleado.CAJERO, crearDatos(1L, 1L, 2L));

        assertNull(cajero.getZonaId());
        assertTrue(cajero.getZonaIds().isEmpty());
    }
}
