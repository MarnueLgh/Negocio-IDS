package mx.unam.fca.scvi.inventario.aplicacion.dto;

import lombok.Builder;
import lombok.Value;
import mx.unam.fca.scvi.inventario.dominio.HistorialPrecioCosto;
import mx.unam.fca.scvi.inventario.dominio.OrigenCambioPrecioCosto;

import java.time.LocalDateTime;

/**
 * Datos de un registro del historial de cambios de precio y costo devueltos
 * por la API (historias INV-06 e INV-08).
 * Responsabilidad principal: exponer la trazabilidad de modificaciones sin
 * serializar la entidad JPA HistorialPrecioCosto ni sus relaciones LAZY. Es
 * inmutable (@Value).
 *
 * @author González Saucedo Oscar Equipo 1
 * @author Islas López Isis Jezabel Equipo 1
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 08-12-2026
 *
 * Fecha modificación: 08-12-2026
 */
@Value
@Builder
public class HistorialPrecioCostoRespuestaDto {

    Long historialPrecioCostoId;
    Long articuloId;
    String nombreArticulo;
    Long recepcionId;
    Double precioAnterior;
    Double precioNuevo;
    Double costoAnterior;
    Double costoNuevo;
    OrigenCambioPrecioCosto origen;
    String motivo;
    LocalDateTime fechaCambio;

    /**
     * Crea un DTO inmutable a partir de una entidad HistorialPrecioCosto. Debe
     * invocarse dentro de una transacción o con las relaciones articulo y
     * recepcion precargadas.
     *
     * @param historial entidad HistorialPrecioCosto persistida.
     * @return DTO con el detalle auditable del cambio de precio y/o costo.
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    public static HistorialPrecioCostoRespuestaDto crearDesdeEntidad(HistorialPrecioCosto historial) {
        return HistorialPrecioCostoRespuestaDto.builder()
                .historialPrecioCostoId(historial.getHistorialPrecioCostoId())
                .articuloId(historial.getArticulo().getArticuloId())
                .nombreArticulo(historial.getArticulo().getNombre())
                .recepcionId(historial.getRecepcion() != null ? historial.getRecepcion().getRecepcionId() : null)
                .precioAnterior(historial.getPrecioAnterior())
                .precioNuevo(historial.getPrecioNuevo())
                .costoAnterior(historial.getCostoAnterior())
                .costoNuevo(historial.getCostoNuevo())
                .origen(historial.getOrigen())
                .motivo(historial.getMotivo())
                .fechaCambio(historial.getFechaCambio())
                .build();
    }
}
