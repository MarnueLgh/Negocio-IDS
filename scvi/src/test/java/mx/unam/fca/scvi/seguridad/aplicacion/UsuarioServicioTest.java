package mx.unam.fca.scvi.seguridad.aplicacion;

import mx.unam.fca.scvi.seguridad.aplicacion.dto.InicioSesionSolicitudDto;
import mx.unam.fca.scvi.seguridad.aplicacion.dto.UsuarioSolicitudDto;
import mx.unam.fca.scvi.seguridad.aplicacion.excepcion.AccesoDenegadoExcepcion;
import mx.unam.fca.scvi.seguridad.aplicacion.excepcion.CredencialesInvalidasExcepcion;
import mx.unam.fca.scvi.seguridad.aplicacion.excepcion.UsuarioDuplicadoExcepcion;
import mx.unam.fca.scvi.seguridad.dominio.CifradorContrasena;
import mx.unam.fca.scvi.seguridad.dominio.Perfil;
import mx.unam.fca.scvi.seguridad.dominio.Subsistema;
import mx.unam.fca.scvi.seguridad.dominio.Usuario;
import mx.unam.fca.scvi.seguridad.infraestructura.IUsuarioRepositorio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias de UsuarioServicio con Mockito.
 *
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@ExtendWith(MockitoExtension.class)
class UsuarioServicioTest {

    @Mock
    private IUsuarioRepositorio usuarioRepositorio;

    @Mock
    private PerfilServicio perfilServicio;

    @Mock
    private CifradorContrasena cifradorContrasena;

    @InjectMocks
    private UsuarioServicio usuarioServicio;

    private Perfil crearPerfil(String nombre, Subsistema subsistema) {
        return Perfil.builder().perfilId(1L).nombre(nombre).subsistema(subsistema).build();
    }

    private Usuario crearUsuario(Perfil perfil, boolean activo) {
        return Usuario.builder()
                .usuarioId(1L).nombreUsuario("isis").nombreCompleto("Isis Islas")
                .contrasenaCifrada("sal:hash").perfil(perfil).activo(activo)
                .build();
    }

    @Test
    void registrarUsuario_datosValidos_guardaContrasenaCifrada() {
        UsuarioSolicitudDto solicitud = UsuarioSolicitudDto.builder()
                .nombreUsuario("Isis").nombreCompleto("Isis Islas").contrasena("Secreta123").perfilId(1L)
                .build();
        when(usuarioRepositorio.existsByNombreUsuario("isis")).thenReturn(false);
        when(perfilServicio.obtenerPerfil(1L)).thenReturn(crearPerfil("ALMACENISTA", Subsistema.INVENTARIO));
        when(cifradorContrasena.cifrar("Secreta123")).thenReturn("sal:hash");
        when(usuarioRepositorio.save(any(Usuario.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

        Usuario guardado = usuarioServicio.registrarUsuario(solicitud);

        assertEquals("isis", guardado.getNombreUsuario());
        assertEquals("sal:hash", guardado.getContrasenaCifrada());
    }

    @Test
    void registrarUsuario_nombreRepetido_lanzaUsuarioDuplicado() {
        UsuarioSolicitudDto solicitud = UsuarioSolicitudDto.builder()
                .nombreUsuario("isis").nombreCompleto("Isis Islas").contrasena("Secreta123").perfilId(1L)
                .build();
        when(usuarioRepositorio.existsByNombreUsuario("isis")).thenReturn(true);

        assertThrows(UsuarioDuplicadoExcepcion.class, () -> usuarioServicio.registrarUsuario(solicitud));
        verify(usuarioRepositorio, never()).save(any());
    }

    @Test
    void iniciarSesion_contrasenaIncorrecta_lanzaCredencialesInvalidas() {
        Usuario usuario = crearUsuario(crearPerfil("ALMACENISTA", Subsistema.INVENTARIO), true);
        when(usuarioRepositorio.findByNombreUsuario("isis")).thenReturn(Optional.of(usuario));
        when(cifradorContrasena.coincide("mala", "sal:hash")).thenReturn(false);
        InicioSesionSolicitudDto solicitud = new InicioSesionSolicitudDto("isis", "mala");

        assertThrows(CredencialesInvalidasExcepcion.class, () -> usuarioServicio.iniciarSesion(solicitud));
    }

    @Test
    void validarAcceso_perfilDeOtroSubsistema_lanzaAccesoDenegado() {
        Usuario usuario = crearUsuario(crearPerfil("ALMACENISTA", Subsistema.INVENTARIO), true);
        when(usuarioRepositorio.findByNombreUsuario("isis")).thenReturn(Optional.of(usuario));

        assertThrows(AccesoDenegadoExcepcion.class,
                () -> usuarioServicio.validarAcceso("isis", Subsistema.VENTAS));
    }

    @Test
    void validarAcceso_administrador_puedeEntrarACualquierSubsistema() {
        Usuario usuario = crearUsuario(crearPerfil("ADMINISTRADOR", Subsistema.SEGURIDAD), true);
        when(usuarioRepositorio.findByNombreUsuario("isis")).thenReturn(Optional.of(usuario));

        assertDoesNotThrow(() -> usuarioServicio.validarAcceso("isis", Subsistema.COMPRAS));
    }
}
