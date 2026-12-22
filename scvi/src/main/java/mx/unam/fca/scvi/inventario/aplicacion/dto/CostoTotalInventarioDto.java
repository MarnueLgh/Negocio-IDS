package mx.unam.fca.scvi.inventario.aplicacion.dto;

import lombok.Builder;
import lombok.Value;

import java.time.LocalDateTime;

/**
 * Resultado del reporte de costo total del inventario (historia INV-13).
 * Responsabilidad principal: encapsular el valor monetario acumulado del
 * inventario activo junto con la fecha y hora del cálculo en horario de la
 * Ciudad de México (GMT-6). Es inmutable (@Value).
 *
 * @author Islas López Isis Jezabel Equipo 1
 * @author González Saucedo Oscar Equipo 1
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 26-11-2026
 * Fecha modificación: 26-11-2026
 */
@Value
@Builder
public class CostoTotalInventarioDto {

    Double costoTotal;
    LocalDateTime fechaConsulta;
}
