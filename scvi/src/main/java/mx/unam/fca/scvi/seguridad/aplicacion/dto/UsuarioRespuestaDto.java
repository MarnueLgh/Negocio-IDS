package mx.unam.fca.scvi.seguridad.aplicacion.dto;

import lombok.Builder;
import lombok.Value;
import mx.unam.fca.scvi.seguridad.dominio.Subsistema;
import mx.unam.fca.scvi.seguridad.dominio.Usuario;

/**
 * Respuesta con los datos públicos de un usuario. Nunca incluye la
 * contraseña, ni siquiera cifrada.
 *
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@Value
@Builder
public class UsuarioRespuestaDto {

    Long usuarioId;
    String nombreUsuario;
    String nombreCompleto;
    String perfil;
    Subsistema subsistema;
    Boolean activo;

    /**
     * Convierte una entidad Usuario en su DTO de respuesta.
     *
     * @param usuario entidad que se desea convertir.
     * @return DTO sin datos sensibles.
     * @author González de Santiago Zurisadai Equipo 1
     */
    public static UsuarioRespuestaDto desdeEntidad(Usuario usuario) {
        return UsuarioRespuestaDto.builder()
                .usuarioId(usuario.getUsuarioId())
                .nombreUsuario(usuario.getNombreUsuario())
                .nombreCompleto(usuario.getNombreCompleto())
                .perfil(usuario.getPerfil().getNombre())
                .subsistema(usuario.getPerfil().getSubsistema())
                .activo(usuario.getActivo())
                .build();
    }
}
