package mx.unam.fca.scvi.inventario.aplicacion.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Datos que envía el administrador para modificar el precio y/o costo de un
 * artículo (historia INV-06).
 * Responsabilidad principal: validar la entrada de la API permitiendo cambiar
 * únicamente precio, costo o ambos, siempre con un motivo obligatorio.
 * Reglas de negocio: las existencias NO se incluyen ni pueden editarse desde
 * esta historia (solo vía ajustes de INV-11); precio y costo usan Double y no
 * pueden ser negativos; debe indicarse al menos uno de los dos montos.
 *
 * @author González Saucedo Oscar Equipo 1
 * @author Islas López Isis Jezabel Equipo 1
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 08-12-2026
 *
 * Fecha modificación: 08-12-2026
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ArticuloPrecioCostoSolicitudDto {

    @PositiveOrZero(message = "El precio no puede ser negativo")
    private Double precio;

    @PositiveOrZero(message = "El costo no puede ser negativo")
    private Double costo;

    @NotBlank(message = "El motivo del cambio es obligatorio")
    @Size(max = 255, message = "El motivo admite máximo 255 caracteres")
    private String motivo;

    /**
     * Comprueba que la solicitud incluya al menos un nuevo precio o un nuevo
     * costo. El nombre usa el prefijo "is" porque Jakarta Validation solo
     * evalúa {@code @AssertTrue} en métodos con forma de propiedad (regla
     * 4.7.1).
     *
     * @return true si precio o costo fue informado; false si ambos son nulos.
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @AssertTrue(message = "Debe indicar al menos un nuevo precio o un nuevo costo")
    public boolean isAlMenosUnMontoPresente() {
        return precio != null || costo != null;
    }
}
