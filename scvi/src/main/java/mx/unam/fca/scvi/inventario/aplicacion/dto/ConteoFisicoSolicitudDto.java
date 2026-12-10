package mx.unam.fca.scvi.inventario.aplicacion.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/**
 * Datos para capturar un conteo físico (INV-10). Debe traer bodegaId o
 * almacenId, solo uno.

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
public class ConteoFisicoSolicitudDto {

    @NotNull(message = "El artículo es obligatorio")
    private Long articuloId;

    private Long bodegaId;

    private Long almacenId;

    @NotNull(message = "La cantidad contada es obligatoria")
    @PositiveOrZero(message = "La cantidad contada no puede ser negativa")
    private Integer cantidadContada;

    @NotBlank(message = "El encargado es obligatorio")
    @Size(max = 100, message = "El encargado admite máximo 100 caracteres")
    private String encargado;

    @NotNull(message = "La fecha del conteo es obligatoria")
    @PastOrPresent(message = "La fecha del conteo no puede ser futura")
    private LocalDate fechaConteo;

    @Size(max = 255, message = "Las observaciones admiten máximo 255 caracteres")
    private String observaciones;
}
