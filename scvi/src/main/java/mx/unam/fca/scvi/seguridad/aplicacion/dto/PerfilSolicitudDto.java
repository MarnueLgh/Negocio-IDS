package mx.unam.fca.scvi.seguridad.aplicacion.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import mx.unam.fca.scvi.seguridad.dominio.Subsistema;

/**
 * Datos que se reciben para registrar un perfil nuevo. Cada equipo usa este
 * DTO para dar de alta los perfiles de su subsistema.
 *
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PerfilSolicitudDto {

    @NotBlank(message = "El nombre del perfil es obligatorio")
    @Size(max = 50, message = "El nombre del perfil no puede superar 50 caracteres")
    private String nombre;

    @NotNull(message = "El subsistema es obligatorio")
    private Subsistema subsistema;

    @Size(max = 255, message = "La descripción no puede superar 255 caracteres")
    private String descripcion;
}
