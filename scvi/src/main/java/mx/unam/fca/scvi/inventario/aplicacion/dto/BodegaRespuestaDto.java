package mx.unam.fca.scvi.inventario.aplicacion.dto;

import lombok.Builder;
import lombok.Value;
import mx.unam.fca.scvi.inventario.dominio.Bodega;

/**
 * Datos de una bodega que devuelve la API (historia INV-01).
 * Responsabilidad principal: exponer la información de la bodega sin devolver
 * directamente la entidad JPA Bodega. Es inmutable (@Value).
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
public class BodegaRespuestaDto {

    Long bodegaId;
    String nombre;
    String descripcion;

    /**
     * Crea un DTO de respuesta inmutable a partir de una entidad Bodega.
     *
     * @param bodega entidad Bodega persistida en la base de datos.
     * @return DTO con los datos públicos de la bodega.
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 26-11-2026
     * Fecha modificación: 26-11-2026
     */
    public static BodegaRespuestaDto crearDesdeEntidad(Bodega bodega) {
        return BodegaRespuestaDto.builder()
                .bodegaId(bodega.getBodegaId())
                .nombre(bodega.getNombre())
                .descripcion(bodega.getDescripcion())
                .build();
    }
}
