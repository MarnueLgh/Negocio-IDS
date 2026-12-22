package mx.unam.fca.scvi.ventas.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;
import mx.unam.fca.scvi.ventas.common.NoEncontradoException;
import mx.unam.fca.scvi.ventas.common.ReglaNegocioException;
import mx.unam.fca.scvi.ventas.dao.ClienteDao;
import mx.unam.fca.scvi.ventas.dao.VendedorDao;
import mx.unam.fca.scvi.ventas.model.Cliente;
import mx.unam.fca.scvi.ventas.model.Empleado;
import mx.unam.fca.scvi.ventas.model.TipoEmpleado;
import mx.unam.fca.scvi.ventas.service.AsignacionVendedorService.VendedorAsignado;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Pruebas unitarias de AsignacionVendedorService (V-04), con los DAO simulados.
 * El cliente pertenece a la zona 2 y el vendedor atiende las zonas 1, la principal, y 2.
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
class AsignacionVendedorServiceUnitarioTest {

    private static final long CLIENTE_ID = 7L;
    private static final long VENDEDOR_ID = 9L;
    private static final VendedorAsignado ASIGNADO =
            new VendedorAsignado(CLIENTE_ID, "Ferretería", VENDEDOR_ID, "Laura", "5522222222");

    @Mock
    private ClienteDao clienteDao;
    @Mock
    private VendedorDao vendedorDao;
    @InjectMocks
    private AsignacionVendedorService asignacionService;

    private Cliente cliente;
    private Empleado vendedor;

    /**
     * Simula un cliente sin vendedor asignado y un vendedor que atiende su zona.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @BeforeEach
    void prepararDatos() {
        cliente = new Cliente(CLIENTE_ID, "Ferretería", "FER010101AB1", "Calle 1", "5511111111", null, null,
                BigDecimal.ZERO, 0, true, 2L);
        vendedor = new Empleado(VENDEDOR_ID, "Laura", "5522222222", "Calle 2", TipoEmpleado.VENDEDOR, BigDecimal.ONE,
                true, 1L, Set.of(1L, 2L));
        lenient().when(clienteDao.buscarCliente(CLIENTE_ID)).thenReturn(Optional.of(cliente));
        lenient().when(vendedorDao.buscarPorId(VENDEDOR_ID)).thenReturn(Optional.of(vendedor));
    }

    /**
     * Comprueba el mensaje de una consulta sin vendedor válido.
     *
     * @param mensaje mensaje esperado.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private void comprobarSinVendedor(String mensaje) {
        assertEquals(mensaje, assertThrows(NoEncontradoException.class,
                () -> asignacionService.consultarVendedor(CLIENTE_ID)).getMessage());
    }

    /**
     * Asigna y consulta a un vendedor que atiende la zona del cliente, aunque no sea su zona principal.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void asignaYConsultaAlVendedor() {
        assertEquals(ASIGNADO, asignacionService.asignarVendedor(CLIENTE_ID, VENDEDOR_ID));
        verify(clienteDao).actualizarVendedor(CLIENTE_ID, VENDEDOR_ID);

        cliente.setVendedorId(VENDEDOR_ID);
        assertEquals(ASIGNADO, asignacionService.consultarVendedor(CLIENTE_ID));
    }

    /**
     * Distingue al cliente sin vendedor del que tiene una asignación que dejó de ser válida.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void indicaCuandoNoHayVendedorValido() {
        comprobarSinVendedor("El cliente Ferretería no tiene vendedor asignado");

        String noValido = "El vendedor asignado al cliente Ferretería está dado de baja o ya no atiende su zona; "
                + "asigne otro vendedor";
        cliente.setVendedorId(VENDEDOR_ID);
        vendedor.setActivo(false);
        comprobarSinVendedor(noValido);
        vendedor.setActivo(true);
        cliente.setZonaId(3L);
        comprobarSinVendedor(noValido);
    }

    /**
     * Rechaza asignaciones inválidas sin guardar nada.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void rechazaAsignacionesInvalidas() {
        assertThrows(NoEncontradoException.class, () -> asignacionService.asignarVendedor(99L, VENDEDOR_ID));
        assertThrows(NoEncontradoException.class, () -> asignacionService.asignarVendedor(CLIENTE_ID, 99L));
        comprobarRechazo(null);
        cliente.setZonaId(3L);
        comprobarRechazo(VENDEDOR_ID);
        cliente.setZonaId(2L);
        vendedor.setActivo(false);
        comprobarRechazo(VENDEDOR_ID);
        vendedor.setActivo(true);
        cliente.setActivo(false);
        comprobarRechazo(VENDEDOR_ID);
        verify(clienteDao, never()).actualizarVendedor(anyLong(), any());
    }

    /**
     * Comprueba que una asignación incumple una regla de negocio.
     *
     * @param vendedorId vendedor por asignar.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private void comprobarRechazo(Long vendedorId) {
        assertThrows(ReglaNegocioException.class, () -> asignacionService.asignarVendedor(CLIENTE_ID, vendedorId));
    }

    /**
     * Quita la asignación de un cliente existente.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void eliminaLaAsignacion() {
        asignacionService.eliminarAsignacion(CLIENTE_ID);

        verify(clienteDao).actualizarVendedor(CLIENTE_ID, null);
        assertThrows(NoEncontradoException.class, () -> asignacionService.eliminarAsignacion(99L));
    }
}
