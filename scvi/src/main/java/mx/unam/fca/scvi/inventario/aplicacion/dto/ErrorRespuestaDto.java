package mx.unam.fca.scvi.inventario.aplicacion.dto;

import lombok.Builder;
import lombok.Value;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Respuesta uniforme de error para las APIs del subsistema de Inventario.
 * Responsabilidad principal: presentar mensajes comprensibles al cliente sin
 * exponer trazas internas (stack traces), cumpliendo la regla 19. Es inmutable
 * (@Value).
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
public class ErrorRespuestaDto {

    LocalDateTime fechaHora;
    int estado;
    String error;
    String mensaje;
    Map<String, String> detalles;
}
