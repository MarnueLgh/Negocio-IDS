package mx.unam.fca.scvi.inventario.aplicacion.dto;

import lombok.Builder;
import lombok.Value;
import mx.unam.fca.scvi.inventario.dominio.Anaquel;

/**
 * Datos de un anaquel que devuelve la API (INV-03).

 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@Value
@Builder
public class AnaquelRespuestaDto {

    Long anaquelId;
    String pasillo;
    String estante;
    Long bodegaId;
    Long almacenId;
    String ubicacion;
    Boolean activo;

    /**
     * Crea el DTO a partir de la entidad.
     *
     * @param anaquel entidad guardada.
     * @return DTO con los datos públicos del anaquel.
     */
    public static AnaquelRespuestaDto crearDesdeEntidad(Anaquel anaquel) {
        boolean enBodega = anaquel.getBodega() != null;
        return AnaquelRespuestaDto.builder()
                .anaquelId(anaquel.getAnaquelId())
                .pasillo(anaquel.getPasillo())
                .estante(anaquel.getEstante())
                .bodegaId(enBodega ? anaquel.getBodega().getBodegaId() : null)
                .almacenId(enBodega ? null : anaquel.getAlmacen().getAlmacenId())
                .ubicacion(enBodega ? "Bodega " + anaquel.getBodega().getNombre()
                        : "Almacén " + anaquel.getAlmacen().getNombre())
                .activo(anaquel.getActivo())
                .build();
    }
}
