package mx.unam.fca.scvi.inventario.aplicacion.dto;

import lombok.Builder;
import lombok.Value;
import mx.unam.fca.scvi.inventario.dominio.ExistenciaUbicacion;

/**
 * Existencias de un artículo en una ubicación (INV-09).

 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@Value
@Builder
public class ExistenciaUbicacionRespuestaDto {

    Long articuloId;
    Long bodegaId;
    Long almacenId;
    String ubicacion;
    Integer cantidad;

    /**
     * Crea el DTO a partir de la entidad.
     *
     * @param existencia entidad guardada.
     * @return DTO de respuesta.
     */
    public static ExistenciaUbicacionRespuestaDto crearDesdeEntidad(ExistenciaUbicacion existencia) {
        boolean enBodega = existencia.getBodega() != null;
        return ExistenciaUbicacionRespuestaDto.builder()
                .articuloId(existencia.getArticulo().getArticuloId())
                .bodegaId(enBodega ? existencia.getBodega().getBodegaId() : null)
                .almacenId(enBodega ? null : existencia.getAlmacen().getAlmacenId())
                .ubicacion(enBodega ? "Bodega " + existencia.getBodega().getNombre()
                        : "Almacén " + existencia.getAlmacen().getNombre())
                .cantidad(existencia.getCantidad())
                .build();
    }
}
