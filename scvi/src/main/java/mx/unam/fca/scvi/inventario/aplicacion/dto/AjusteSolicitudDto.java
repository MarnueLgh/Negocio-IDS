package mx.unam.fca.scvi.inventario.aplicacion.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import mx.unam.fca.scvi.inventario.dominio.TipoAjuste;

import java.time.LocalDate;

/**
 * Datos que se reciben para registrar un ajuste de inventario (INV-11).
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
@Builder
public class AjusteSolicitudDto {

    @NotNull(message = "El artículo es obligatorio")
    private Long articuloId;

    @NotNull(message = "La bodega es obligatoria")
    private Long bodegaId;

    @NotNull(message = "El tipo de ajuste es obligatorio")
    private TipoAjuste tipo;

    @NotNull(message = "La cantidad debe ser mayor que cero")
    @Positive(message = "La cantidad debe ser mayor que cero")
    private Integer cantidad;

    @NotNull(message = "La fecha de ajuste es obligatoria")
    private LocalDate fechaAjuste;

    @NotBlank(message = "El encargado es obligatorio")
    @Size(max = 100, message = "El encargado no puede superar 100 caracteres")
    private String encargado;

    @NotBlank(message = "El motivo del ajuste es obligatorio")
    @Size(max = 255, message = "El motivo no puede superar 255 caracteres")
    private String motivo;

    @Size(max = 50, message = "La ubicación no puede superar 50 caracteres")
    private String ubicacion;
}
