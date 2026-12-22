package mx.unam.fca.scvi.seguridad.api;

import mx.unam.fca.scvi.seguridad.aplicacion.TokenServicio;
import mx.unam.fca.scvi.seguridad.aplicacion.UsuarioServicio;
import mx.unam.fca.scvi.seguridad.aplicacion.excepcion.AccesoDenegadoExcepcion;
import mx.unam.fca.scvi.seguridad.dominio.Subsistema;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

/**
 * Pruebas del filtro de autenticación con peticiones simuladas de Spring.
 * Se revisa que la cadena siga solo cuando el token y el perfil son válidos.
 *
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@ExtendWith(MockitoExtension.class)
class AutenticacionFiltroTest {

    @Mock
    private TokenServicio tokenServicio;

    @Mock
    private UsuarioServicio usuarioServicio;

    private AutenticacionFiltro filtro;
    private MockHttpServletResponse respuesta;
    private MockFilterChain cadena;

    @BeforeEach
    void preparar() {
        filtro = new AutenticacionFiltro(tokenServicio, usuarioServicio, new String[]{"/api/inventario/"});
        respuesta = new MockHttpServletResponse();
        cadena = new MockFilterChain();
    }

    @Test
    void rutaProtegidaSinToken_responde401YNoLlegaAlControlador() throws Exception {
        MockHttpServletRequest peticion = new MockHttpServletRequest("GET", "/api/inventario/articulos");

        filtro.doFilter(peticion, respuesta, cadena);

        assertEquals(401, respuesta.getStatus());
        assertNull(cadena.getRequest());
    }

    @Test
    void tokenValidoConPerfilDeInventario_dejaPasarLaPeticion() throws Exception {
        MockHttpServletRequest peticion = new MockHttpServletRequest("GET", "/api/inventario/articulos");
        peticion.addHeader("Authorization", "Bearer token-valido");
        when(tokenServicio.validarToken("token-valido")).thenReturn("zuri");

        filtro.doFilter(peticion, respuesta, cadena);

        assertNotNull(cadena.getRequest());
    }

    @Test
    void perfilDeOtroSubsistema_responde403() throws Exception {
        MockHttpServletRequest peticion = new MockHttpServletRequest("GET", "/api/inventario/articulos");
        peticion.addHeader("Authorization", "Bearer token-ventas");
        when(tokenServicio.validarToken("token-ventas")).thenReturn("vendedor");
        doThrow(new AccesoDenegadoExcepcion("sin acceso"))
                .when(usuarioServicio).validarAcceso("vendedor", Subsistema.INVENTARIO);

        filtro.doFilter(peticion, respuesta, cadena);

        assertEquals(403, respuesta.getStatus());
        assertNull(cadena.getRequest());
    }

    @Test
    void rutaNoProtegida_pasaSinRevisarToken() throws Exception {
        MockHttpServletRequest peticion = new MockHttpServletRequest("GET", "/api/ventas/tickets");

        filtro.doFilter(peticion, respuesta, cadena);

        assertNotNull(cadena.getRequest());
    }
}
