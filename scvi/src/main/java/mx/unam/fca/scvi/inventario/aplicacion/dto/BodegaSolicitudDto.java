package mx.unam.fca.scvi.inventario.aplicacion.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import mx.unam.fca.scvi.inventario.dominio.Bodega;

/**
 * Datos que envía el cliente para registrar una bodega (historia INV-01).
 * Responsabilidad principal: validar la entrada de la API antes de crear la
 * entidad Bodega sin exponerla directamente.
 * Reglas de negocio: el nombre es obligatorio y no debe superar los 100
 * caracteres.
 *
 * @author González Saucedo Oscar Equipo 1
 * @author Islas López Isis Jezabel Equipo 1
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 26-11-2026
 * Fecha modificación: 26-11-2026
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BodegaSolicitudDto {

    @NotBlank(message = "El nombre de la bodega es obligatorio")
    @Size(max = 100, message = "El nombre de la bodega admite máximo 100 caracteres")
    private String nombre;

    @Size(max = 255, message = "La descripción de la bodega admite máximo 255 caracteres")
    private String descripcion;
}
