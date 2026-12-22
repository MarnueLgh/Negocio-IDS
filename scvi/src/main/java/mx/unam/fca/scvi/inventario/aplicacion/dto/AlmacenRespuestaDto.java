package mx.unam.fca.scvi.inventario.aplicacion.dto;

import lombok.Builder;
import lombok.Value;
import mx.unam.fca.scvi.inventario.dominio.Almacen;

/**
 * Datos de un almacén de distribución que devuelve la API (historia INV-02).
 * Responsabilidad principal: exponer la información del almacén sin serializar
 * directamente la entidad JPA Almacen. Es inmutable (@Value).
 *
 * @author González Saucedo Oscar Equipo 1
 * @author Islas López Isis Jezabel Equipo 1
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 26-11-2026
 * Fecha modificación: 26-11-2026
 */
@Value
@Builder
public class AlmacenRespuestaDto {

    Long almacenId;
    String nombre;
    String direccion;
    Boolean activo;

    /**
     * Crea un DTO de respuesta inmutable a partir de una entidad Almacen.
     *
     * @param almacen entidad Almacen persistida en la base de datos.
     * @return DTO con los datos públicos del almacén.
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 26-11-2026
     * Fecha modificación: 26-11-2026
     */
    public static AlmacenRespuestaDto crearDesdeEntidad(Almacen almacen) {
        return AlmacenRespuestaDto.builder()
                .almacenId(almacen.getAlmacenId())
                .nombre(almacen.getNombre())
                .direccion(almacen.getDireccion())
                .activo(almacen.getActivo())
                .build();
    }
}
