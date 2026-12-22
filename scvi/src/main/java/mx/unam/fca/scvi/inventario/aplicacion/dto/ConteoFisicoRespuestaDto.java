package mx.unam.fca.scvi.inventario.aplicacion.dto;

import lombok.Builder;
import lombok.Value;
import mx.unam.fca.scvi.inventario.dominio.ConteoFisico;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Resultado de un conteo físico (INV-10): stock físico, stock lógico y la
 * diferencia entre ambos.

 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@Value
@Builder
public class ConteoFisicoRespuestaDto {

    Long conteoFisicoId;
    Long articuloId;
    String articulo;
    String ubicacion;
    Integer cantidadContada;
    Integer cantidadSistema;
    Integer diferencia;
    String encargado;
    LocalDate fechaConteo;
    String observaciones;
    LocalDateTime fechaRegistro;

    /**
     * Crea el DTO a partir de la entidad.
     *
     * @param conteo entidad guardada.
     * @return DTO de respuesta.
     */
    public static ConteoFisicoRespuestaDto crearDesdeEntidad(ConteoFisico conteo) {
        return ConteoFisicoRespuestaDto.builder()
                .conteoFisicoId(conteo.getConteoFisicoId())
                .articuloId(conteo.getArticulo().getArticuloId())
                .articulo(conteo.getArticulo().getNombre())
                .ubicacion(conteo.getBodega() != null ? "Bodega " + conteo.getBodega().getNombre()
                        : "Almacén " + conteo.getAlmacen().getNombre())
                .cantidadContada(conteo.getCantidadContada())
                .cantidadSistema(conteo.getCantidadSistema())
                .diferencia(conteo.getDiferencia())
                .encargado(conteo.getEncargado())
                .fechaConteo(conteo.getFechaConteo())
                .observaciones(conteo.getObservaciones())
                .fechaRegistro(conteo.getFechaRegistro())
                .build();
    }
}
