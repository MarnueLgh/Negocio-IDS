package mx.unam.fca.scvi.inventario.aplicacion.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import mx.unam.fca.scvi.inventario.dominio.Almacen;

/**
 * Datos que envía el cliente para registrar un almacén de distribución
 * (historia INV-02).
 * Responsabilidad principal: validar la entrada de la API antes de crear la
 * entidad Almacen, evitando que el cliente envíe campos controlados por el
 * sistema como almacenId o activo.
 * Reglas de negocio: nombre y dirección son obligatorios y respetan los
 * límites de longitud establecidos.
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
public class AlmacenSolicitudDto {

    @NotBlank(message = "El nombre del almacén es obligatorio")
    @Size(max = 100, message = "El nombre del almacén admite máximo 100 caracteres")
    private String nombre;

    @NotBlank(message = "La dirección del almacén es obligatoria")
    @Size(max = 255, message = "La dirección del almacén admite máximo 255 caracteres")
    private String direccion;
}
