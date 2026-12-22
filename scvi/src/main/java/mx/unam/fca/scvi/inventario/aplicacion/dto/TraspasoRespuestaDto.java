package mx.unam.fca.scvi.inventario.aplicacion.dto;

import lombok.Builder;
import lombok.Value;
import mx.unam.fca.scvi.inventario.dominio.Traspaso;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Datos de un traspaso que devuelve la API (INV-09).

 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@Value
@Builder(toBuilder = true)
public class TraspasoRespuestaDto {

    Long traspasoId;
    Long articuloId;
    String articulo;
    String origen;
    String destino;
    Integer cantidad;
    LocalDate fechaTraspaso;
    String encargado;
    String motivo;
    LocalDateTime fechaRegistro;
    Integer existenciasOrigen;
    Integer existenciasDestino;

    /**
     * Crea el DTO a partir de la entidad (sin las existencias resultantes).
     *
     * @param traspaso entidad guardada.
     * @return DTO de respuesta.
     */
    public static TraspasoRespuestaDto crearDesdeEntidad(Traspaso traspaso) {
        return TraspasoRespuestaDto.builder()
                .traspasoId(traspaso.getTraspasoId())
                .articuloId(traspaso.getArticulo().getArticuloId())
                .articulo(traspaso.getArticulo().getNombre())
                .origen(traspaso.getBodegaOrigen() != null
                        ? "Bodega " + traspaso.getBodegaOrigen().getNombre()
                        : "Almacén " + traspaso.getAlmacenOrigen().getNombre())
                .destino("Almacén " + traspaso.getAlmacenDestino().getNombre())
                .cantidad(traspaso.getCantidad())
                .fechaTraspaso(traspaso.getFechaTraspaso())
                .encargado(traspaso.getEncargado())
                .motivo(traspaso.getMotivo())
                .fechaRegistro(traspaso.getFechaRegistro())
                .build();
    }
}
