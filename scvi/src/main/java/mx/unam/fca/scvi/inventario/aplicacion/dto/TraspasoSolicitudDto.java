package mx.unam.fca.scvi.inventario.aplicacion.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/**
 * Datos para registrar un traspaso (INV-09). El origen es una bodega o un
 * almacén (solo uno); el destino siempre es un almacén de distribución.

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
public class TraspasoSolicitudDto {

    @NotNull(message = "El artículo es obligatorio")
    private Long articuloId;

    private Long bodegaOrigenId;

    private Long almacenOrigenId;

    @NotNull(message = "El almacén destino es obligatorio")
    private Long almacenDestinoId;

    @NotNull(message = "La cantidad es obligatoria")
    @Positive(message = "La cantidad debe ser mayor que cero")
    private Integer cantidad;

    @NotNull(message = "La fecha del traspaso es obligatoria")
    @PastOrPresent(message = "La fecha del traspaso no puede ser futura")
    private LocalDate fechaTraspaso;

    @NotBlank(message = "El encargado es obligatorio")
    @Size(max = 100, message = "El encargado admite máximo 100 caracteres")
    private String encargado;

    @NotBlank(message = "El motivo es obligatorio")
    @Size(max = 255, message = "El motivo admite máximo 255 caracteres")
    private String motivo;
}
