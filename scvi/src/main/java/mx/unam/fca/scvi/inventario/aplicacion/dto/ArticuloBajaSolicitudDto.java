package mx.unam.fca.scvi.inventario.aplicacion.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Datos para dar de baja un artículo (historia INV-05).
 * Reglas de negocio: el motivo es obligatorio para conservar la trazabilidad
 * de por qué el artículo dejó de estar disponible.
 *
 * @author Islas López Isis Jezabel Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ArticuloBajaSolicitudDto {

    @NotBlank(message = "El motivo de la baja es obligatorio")
    @Size(max = 255, message = "El motivo admite máximo 255 caracteres")
    private String motivo;
}
