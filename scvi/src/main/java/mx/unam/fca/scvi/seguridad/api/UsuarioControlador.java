package mx.unam.fca.scvi.seguridad.api;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mx.unam.fca.scvi.seguridad.aplicacion.TokenServicio;
import mx.unam.fca.scvi.seguridad.aplicacion.UsuarioServicio;
import mx.unam.fca.scvi.seguridad.aplicacion.dto.InicioSesionRespuestaDto;
import mx.unam.fca.scvi.seguridad.aplicacion.dto.InicioSesionSolicitudDto;
import mx.unam.fca.scvi.seguridad.aplicacion.dto.UsuarioRespuestaDto;
import mx.unam.fca.scvi.seguridad.aplicacion.dto.UsuarioSolicitudDto;
import mx.unam.fca.scvi.seguridad.dominio.Usuario;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * API REST de usuarios del subsistema de Seguridad.
 * Responsabilidad principal: recibir las peticiones HTTP y delegarlas a
 * UsuarioServicio. Nunca regresa la entidad Usuario, solo su DTO.
 *
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@RestController
@RequestMapping("/api/seguridad/usuarios")
@RequiredArgsConstructor
public class UsuarioControlador {

    private final UsuarioServicio usuarioServicio;
    private final TokenServicio tokenServicio;

    /**
     * Registra un usuario nuevo.
     *
     * @param solicitud datos del usuario.
     * @return usuario creado, con HTTP 201.
     * @author González de Santiago Zurisadai Equipo 1
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioRespuestaDto registrarUsuario(@Valid @RequestBody UsuarioSolicitudDto solicitud) {
        return UsuarioRespuestaDto.desdeEntidad(usuarioServicio.registrarUsuario(solicitud));
    }

    /**
     * Lista los usuarios registrados.
     *
     * @return lista de usuarios, con HTTP 200.
     * @author González de Santiago Zurisadai Equipo 1
     */
    @GetMapping
    public List<UsuarioRespuestaDto> listarUsuarios() {
        return usuarioServicio.listarUsuarios().stream()
                .map(UsuarioRespuestaDto::desdeEntidad)
                .toList();
    }

    /**
     * Valida usuario y contraseña y entrega un token firmado. El servidor no
     * guarda sesión: el cliente manda el token en cada petición.
     *
     * @param solicitud credenciales.
     * @return token y datos del usuario, con HTTP 200 (401 si son incorrectas).
     * @author González de Santiago Zurisadai Equipo 1
     */
    @PostMapping("/inicio-sesion")
    public InicioSesionRespuestaDto iniciarSesion(@Valid @RequestBody InicioSesionSolicitudDto solicitud) {
        Usuario usuario = usuarioServicio.iniciarSesion(solicitud);
        return InicioSesionRespuestaDto.builder()
                .token(tokenServicio.generarToken(usuario))
                .tipo("Bearer")
                .usuario(UsuarioRespuestaDto.desdeEntidad(usuario))
                .build();
    }
}
