package mx.unam.fca.scvi.ventas.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import mx.unam.fca.scvi.ventas.common.NoEncontradoException;
import mx.unam.fca.scvi.ventas.common.ReglaNegocioException;
import mx.unam.fca.scvi.ventas.dao.ClienteDao;
import mx.unam.fca.scvi.ventas.dao.ZonaDao;
import mx.unam.fca.scvi.ventas.model.Cliente;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Pruebas unitarias de ClienteService para V-22 (buscar y modificar cliente), con los DAO simulados.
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
class ClienteServiceUnitarioTest {

    private static final long CLIENTE_ID = 7L;

    @Mock
    private ClienteDao clienteDao;
    @Mock
    private ZonaDao zonaDao;
    @InjectMocks
    private ClienteService clienteService;

    private Cliente cliente;

    /**
     * Prepara un cliente con todos sus datos antes de cada prueba.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @BeforeEach
    void prepararCliente() {
        cliente = crearCliente();
    }

    /**
     * Crea el cliente de referencia.
     *
     * @return cliente con todos sus datos.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private Cliente crearCliente() {
        return new Cliente(CLIENTE_ID, "Ferretería Centro", "FCE010101AB1", "Calle 1", "5511111111", "5522222222",
                "Ana", new BigDecimal("1000.00"), 30, true, 3L);
    }

    /**
     * Comprueba que se rechaza la actualización y que el cliente no se modifica ni se guarda.
     *
     * @param telefono teléfono enviado.
     * @param contacto contacto enviado.
     * @param limiteCredito límite de crédito enviado.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private void comprobarRechazo(String telefono, String contacto, BigDecimal limiteCredito) {
        when(clienteDao.buscarCliente(CLIENTE_ID)).thenReturn(Optional.of(cliente));

        assertThrows(ReglaNegocioException.class, () ->
                clienteService.actualizarContactoYCredito(CLIENTE_ID, telefono, contacto, limiteCredito));

        assertEquals(crearCliente(), cliente);
        verify(clienteDao, never()).modificarCliente(any());
    }

    /**
     * Los tres datos editables cambian y el resto del cliente se conserva.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void actualizaSoloTelefonoContactoYLimiteCredito() {
        when(clienteDao.buscarCliente(CLIENTE_ID)).thenReturn(Optional.of(cliente));
        Cliente esperado = crearCliente();
        esperado.setTelefono("5599999999");
        esperado.setContacto("Luis");
        esperado.setLimiteCredito(new BigDecimal("2500.50"));

        Cliente actualizado = clienteService.actualizarContactoYCredito(CLIENTE_ID, " 5599999999 ", " Luis ",
                new BigDecimal("2500.50"));

        assertEquals(esperado, actualizado);
        verify(clienteDao).modificarCliente(esperado);
    }

    /**
     * Los datos omitidos conservan su valor.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void conservaLosDatosOmitidos() {
        when(clienteDao.buscarCliente(CLIENTE_ID)).thenReturn(Optional.of(cliente));
        Cliente esperado = crearCliente();
        esperado.setTelefono("5599999999");

        assertEquals(esperado, clienteService.actualizarContactoYCredito(CLIENTE_ID, "5599999999", null, null));
    }

    /**
     * Un contacto en blanco se elimina porque es un dato opcional.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void eliminaElContactoEnBlanco() {
        when(clienteDao.buscarCliente(CLIENTE_ID)).thenReturn(Optional.of(cliente));

        assertNull(clienteService.actualizarContactoYCredito(CLIENTE_ID, null, " ", null).getContacto());
    }

    /**
     * Los valores en el límite permitido se aceptan.
     *
     * @param limiteCredito límite de crédito válido.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @ParameterizedTest
    @ValueSource(strings = {"0", "9999999999.99", "100.500"})
    void aceptaLimitesDeCreditoValidos(String limiteCredito) {
        when(clienteDao.buscarCliente(CLIENTE_ID)).thenReturn(Optional.of(cliente));
        String telefono = "5".repeat(20);
        String contacto = "a".repeat(120);

        Cliente actualizado = clienteService.actualizarContactoYCredito(CLIENTE_ID, telefono, contacto,
                new BigDecimal(limiteCredito));

        assertEquals(new BigDecimal(limiteCredito), actualizado.getLimiteCredito());
        assertEquals(telefono, actualizado.getTelefono());
        assertEquals(contacto, actualizado.getContacto());
    }

    /**
     * Un límite negativo, excesivo o con más de dos decimales se rechaza sin modificar al cliente.
     *
     * @param limiteCredito límite de crédito inválido.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @ParameterizedTest
    @ValueSource(strings = {"-0.01", "10000000000.00", "10.001"})
    void rechazaLimitesDeCreditoInvalidos(String limiteCredito) {
        comprobarRechazo("5599999999", "Luis", new BigDecimal(limiteCredito));
    }

    /**
     * El teléfono es obligatorio y no puede exceder su columna.
     *
     * @param telefono teléfono inválido.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "555555555555555555555"})
    void rechazaTelefonosInvalidos(String telefono) {
        comprobarRechazo(telefono, "Luis", BigDecimal.TEN);
    }

    /**
     * El contacto no puede exceder su columna.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void rechazaUnContactoDemasiadoLargo() {
        comprobarRechazo("5599999999", "a".repeat(121), BigDecimal.TEN);
    }

    /**
     * Una actualización sin ningún dato se rechaza.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void rechazaUnaActualizacionSinDatos() {
        comprobarRechazo(null, null, null);
    }

    /**
     * Modificar un cliente inexistente avisa que no se encontró.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void rechazaUnClienteInexistente() {
        when(clienteDao.buscarCliente(CLIENTE_ID)).thenReturn(Optional.empty());

        assertThrows(NoEncontradoException.class, () ->
                clienteService.actualizarContactoYCredito(CLIENTE_ID, "5599999999", null, null));
        verify(clienteDao, never()).modificarCliente(any());
    }

    /**
     * La búsqueda quita los espacios exteriores del criterio y devuelve las coincidencias.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void buscaConElCriterioSinEspaciosExteriores() {
        when(clienteDao.buscarPorNombreORfc("centro")).thenReturn(List.of(cliente));

        assertEquals(List.of(cliente), clienteService.buscarPorNombreORfc(" centro "));
    }

    /**
     * Una búsqueda sin coincidencias avisa que no hay datos.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void avisaCuandoLaBusquedaNoTieneCoincidencias() {
        when(clienteDao.buscarPorNombreORfc("nadie")).thenReturn(List.of());

        assertThrows(NoEncontradoException.class, () -> clienteService.buscarPorNombreORfc("nadie"));
    }

    /**
     * Un criterio vacío se rechaza sin consultar la base de datos.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void rechazaUnCriterioVacio() {
        assertThrows(ReglaNegocioException.class, () -> clienteService.buscarPorNombreORfc(" "));
        verify(clienteDao, never()).buscarPorNombreORfc(anyString());
    }
}
