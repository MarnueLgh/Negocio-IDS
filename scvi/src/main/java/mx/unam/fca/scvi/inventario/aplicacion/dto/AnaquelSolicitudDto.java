package mx.unam.fca.scvi.inventario.aplicacion.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Datos para registrar un anaquel (INV-03). Debe traer bodegaId o almacenId,
 * solo uno de los dos; esa regla se valida en UbicacionServicio.

 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AnaquelSolicitudDto {

    @NotBlank(message = "El pasillo es obligatorio")
    @Size(max = 20, message = "El pasillo admite máximo 20 caracteres")
    private String pasillo;

    @NotBlank(message = "El estante es obligatorio")
    @Size(max = 20, message = "El estante admite máximo 20 caracteres")
    private String estante;

    private Long bodegaId;

    private Long almacenId;
}
