package mx.unam.fca.scvi.seguridad.aplicacion.dto;

import lombok.Builder;
import lombok.Value;

/**
 * Respuesta del inicio de sesión: el token que el cliente debe mandar en la
 * cabecera Authorization de cada petición y los datos del usuario.
 *
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@Value
@Builder
public class InicioSesionRespuestaDto {

    String token;
    String tipo;
    UsuarioRespuestaDto usuario;
}
