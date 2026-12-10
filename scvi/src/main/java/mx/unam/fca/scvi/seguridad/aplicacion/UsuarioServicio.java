package mx.unam.fca.scvi.seguridad.aplicacion;

import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import mx.unam.fca.scvi.seguridad.aplicacion.dto.InicioSesionSolicitudDto;
import mx.unam.fca.scvi.seguridad.aplicacion.dto.UsuarioSolicitudDto;
import mx.unam.fca.scvi.seguridad.aplicacion.excepcion.AccesoDenegadoExcepcion;
import mx.unam.fca.scvi.seguridad.aplicacion.excepcion.CredencialesInvalidasExcepcion;
import mx.unam.fca.scvi.seguridad.aplicacion.excepcion.PerfilNoEncontradoExcepcion;
import mx.unam.fca.scvi.seguridad.aplicacion.excepcion.UsuarioDuplicadoExcepcion;
import mx.unam.fca.scvi.seguridad.dominio.CifradorContrasena;
import mx.unam.fca.scvi.seguridad.dominio.Perfil;
import mx.unam.fca.scvi.seguridad.dominio.Subsistema;
import mx.unam.fca.scvi.seguridad.dominio.Usuario;
import mx.unam.fca.scvi.seguridad.infraestructura.IUsuarioRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

/**
 * Lógica de negocio de los usuarios del SCVI.
 * Responsabilidad principal: registrar usuarios, validar su inicio de sesión y
 * revisar si su perfil les permite entrar a un subsistema. Recibe el
 * CifradorContrasena por constructor, así que no depende de un algoritmo
 * concreto (patrón Strategy e inversión de dependencias).
 *
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@Service
@RequiredArgsConstructor
@Log4j2
public class UsuarioServicio {

    private static final ZoneId ZONA_HORARIA_MEXICO = ZoneId.of("America/Mexico_City");

    private final IUsuarioRepositorio usuarioRepositorio;
    private final PerfilServicio perfilServicio;
    private final CifradorContrasena cifradorContrasena;

    /**
     * Registra un usuario nuevo con su contraseña cifrada.
     *
     * @param solicitud datos del usuario.
     * @return usuario guardado.
     * @throws UsuarioDuplicadoExcepcion   si el nombre de usuario ya existe.
     * @throws PerfilNoEncontradoExcepcion si el perfil no existe.
     * @author González de Santiago Zurisadai Equipo 1
     */
    @Transactional
    public Usuario registrarUsuario(UsuarioSolicitudDto solicitud) {
        String nombreUsuario = solicitud.getNombreUsuario().trim().toLowerCase();
        if (usuarioRepositorio.existsByNombreUsuario(nombreUsuario)) {
            throw new UsuarioDuplicadoExcepcion("Ya existe el usuario " + nombreUsuario);
        }
        Perfil perfil = perfilServicio.obtenerPerfil(solicitud.getPerfilId());

        Usuario usuario = Usuario.builder()
                .nombreUsuario(nombreUsuario)
                .nombreCompleto(solicitud.getNombreCompleto().trim())
                .contrasenaCifrada(cifradorContrasena.cifrar(solicitud.getContrasena()))
                .perfil(perfil)
                .activo(true)
                .fechaRegistro(LocalDateTime.now(ZONA_HORARIA_MEXICO))
                .build();
        Usuario guardado = usuarioRepositorio.save(usuario);
        log.info("Usuario {} registrado con perfil {}", guardado.getNombreUsuario(), perfil.getNombre());
        return guardado;
    }

    /**
     * Lista todos los usuarios registrados.
     *
     * @return lista de usuarios.
     * @author González de Santiago Zurisadai Equipo 1
     */
    @Transactional(readOnly = true)
    public List<Usuario> listarUsuarios() {
        return usuarioRepositorio.findAll();
    }

    /**
     * Valida el nombre de usuario y la contraseña.
     *
     * @param solicitud credenciales escritas por el usuario.
     * @return usuario autenticado.
     * @throws CredencialesInvalidasExcepcion si el usuario no existe, está
     *                                        inactivo o la contraseña es
     *                                        incorrecta.
     * @author González de Santiago Zurisadai Equipo 1
     */
    @Transactional(readOnly = true)
    public Usuario iniciarSesion(InicioSesionSolicitudDto solicitud) {
        String nombreUsuario = solicitud.getNombreUsuario().trim().toLowerCase();
        Usuario usuario = usuarioRepositorio.findByNombreUsuario(nombreUsuario)
                .orElseThrow(() -> new CredencialesInvalidasExcepcion("Usuario o contraseña incorrectos"));

        boolean contrasenaCorrecta = cifradorContrasena.coincide(solicitud.getContrasena(),
                usuario.getContrasenaCifrada());
        if (!usuario.getActivo() || !contrasenaCorrecta) {
            log.warn("Intento de inicio de sesión fallido para el usuario {}", nombreUsuario);
            throw new CredencialesInvalidasExcepcion("Usuario o contraseña incorrectos");
        }
        return usuario;
    }

    /**
     * Revisa que el perfil del usuario pertenezca al subsistema indicado. Los
     * perfiles del subsistema SEGURIDAD (administradores) pueden entrar a
     * todos los subsistemas.
     *
     * @param nombreUsuario usuario que intenta realizar la operación.
     * @param subsistema    subsistema al que quiere entrar.
     * @throws CredencialesInvalidasExcepcion si el usuario no existe o está
     *                                        inactivo.
     * @throws AccesoDenegadoExcepcion        si su perfil no tiene acceso.
     * @author González de Santiago Zurisadai Equipo 1
     */
    @Transactional(readOnly = true)
    public void validarAcceso(String nombreUsuario, Subsistema subsistema) {
        Usuario usuario = usuarioRepositorio.findByNombreUsuario(nombreUsuario)
                .filter(Usuario::getActivo)
                .orElseThrow(() -> new CredencialesInvalidasExcepcion("Usuario no válido o inactivo"));

        Subsistema subsistemaDelPerfil = usuario.getPerfil().getSubsistema();
        if (subsistemaDelPerfil != Subsistema.SEGURIDAD && subsistemaDelPerfil != subsistema) {
            throw new AccesoDenegadoExcepcion(
                    "El perfil " + usuario.getPerfil().getNombre() + " no tiene acceso a " + subsistema);
        }
    }
}
