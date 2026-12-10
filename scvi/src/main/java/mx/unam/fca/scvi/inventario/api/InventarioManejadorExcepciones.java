package mx.unam.fca.scvi.inventario.api;

import lombok.extern.log4j.Log4j2;
import mx.unam.fca.scvi.inventario.aplicacion.dto.ErrorRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.RecursoDuplicadoExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.RecursoNoEncontradoExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.ReglaNegocioInventarioExcepcion;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Manejador global de excepciones acotado exclusivamente al subsistema de
 * Inventario.
 * Responsabilidad principal: traducir las excepciones de negocio, validación y
 * formato de entrada a respuestas HTTP uniformes (ErrorRespuestaDto) sin
 * exponer trazas internas al usuario final (regla 19). Limita su alcance al
 * paquete mx.unam.fca.scvi.inventario para no afectar a Compras ni a Ventas.
 *
 * @author González Saucedo Oscar Equipo 1
 * @author Islas López Isis Jezabel Equipo 1
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 26-11-2026
 * Fecha modificación: 26-11-2026
 */
@RestControllerAdvice(basePackages = "mx.unam.fca.scvi.inventario")
@Log4j2
public class InventarioManejadorExcepciones {

    private static final ZoneId ZONA_HORARIA_MEXICO = ZoneId.of("America/Mexico_City");

    /**
     * Responde HTTP 404 cuando un recurso solicitado no existe en el
     * inventario.
     *
     * @param excepcion excepción lanzada por un recurso inexistente.
     * @return respuesta HTTP 404 con mensaje descriptivo.
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 26-11-2026
     * Fecha modificación: 26-11-2026
     */
    @ExceptionHandler(RecursoNoEncontradoExcepcion.class)
    public ResponseEntity<ErrorRespuestaDto> responderNoEncontrado(RecursoNoEncontradoExcepcion excepcion) {
        return crearRespuesta(HttpStatus.NOT_FOUND, excepcion.getMessage(), Map.of());
    }

    /**
     * Responde HTTP 409 cuando se intenta registrar un dato único duplicado.
     *
     * @param excepcion excepción lanzada por conflicto de unicidad.
     * @return respuesta HTTP 409 con mensaje descriptivo.
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 26-11-2026
     * Fecha modificación: 26-11-2026
     */
    @ExceptionHandler(RecursoDuplicadoExcepcion.class)
    public ResponseEntity<ErrorRespuestaDto> responderDuplicado(RecursoDuplicadoExcepcion excepcion) {
        return crearRespuesta(HttpStatus.CONFLICT, excepcion.getMessage(), Map.of());
    }

    /**
     * Responde HTTP 400 cuando se incumple una regla de negocio del subsistema
     * de Inventario.
     *
     * @param excepcion excepción de regla de negocio.
     * @return respuesta HTTP 400 con el motivo del rechazo.
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 26-11-2026
     * Fecha modificación: 26-11-2026
     */
    @ExceptionHandler(ReglaNegocioInventarioExcepcion.class)
    public ResponseEntity<ErrorRespuestaDto> responderReglaNegocio(ReglaNegocioInventarioExcepcion excepcion) {
        return crearRespuesta(HttpStatus.BAD_REQUEST, excepcion.getMessage(), Map.of());
    }

    /**
     * Responde HTTP 400 detallando cada campo que falló las validaciones de
     * Jakarta Validation ({@code @Valid}).
     *
     * @param excepcion excepción con el resultado de las validaciones fallidas.
     * @return respuesta HTTP 400 con el mapa de campos y mensajes de error.
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 26-11-2026
     * Fecha modificación: 26-11-2026
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorRespuestaDto> responderValidacion(MethodArgumentNotValidException excepcion) {
        Map<String, String> detalles = new LinkedHashMap<>();
        for (FieldError errorCampo : excepcion.getBindingResult().getFieldErrors()) {
            detalles.putIfAbsent(errorCampo.getField(), errorCampo.getDefaultMessage());
        }
        excepcion.getBindingResult().getGlobalErrors().forEach(
                errorGlobal -> detalles.putIfAbsent(errorGlobal.getObjectName(), errorGlobal.getDefaultMessage()));

        return crearRespuesta(HttpStatus.BAD_REQUEST,
                "Los datos enviados no cumplen con las validaciones requeridas", detalles);
    }

    /**
     * Responde HTTP 400 cuando el cuerpo JSON es inválido, un tipo de dato no
     * corresponde o falta un parámetro obligatorio en la petición.
     *
     * @param excepcion excepción de lectura o conversión de parámetros HTTP.
     * @return respuesta HTTP 400 con mensaje claro para el cliente.
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 26-11-2026
     * Fecha modificación: 26-11-2026
     */
    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class
    })
    public ResponseEntity<ErrorRespuestaDto> responderPeticionInvalida(Exception excepcion) {
        return crearRespuesta(HttpStatus.BAD_REQUEST,
                "Petición inválida: revise el formato y los parámetros enviados", Map.of());
    }

    /**
     * Responde HTTP 501 cuando una operación depende de una historia aún no
     * implementada (como el reporte de baja salida pendiente de INV-11).
     *
     * @param excepcion excepción de operación no implementada.
     * @return respuesta HTTP 501 con mensaje explicativo.
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 26-11-2026
     * Fecha modificación: 26-11-2026
     */
    @ExceptionHandler(UnsupportedOperationException.class)
    public ResponseEntity<ErrorRespuestaDto> responderNoImplementado(UnsupportedOperationException excepcion) {
        return crearRespuesta(HttpStatus.NOT_IMPLEMENTED, excepcion.getMessage(), Map.of());
    }

    /**
     * Registra en bitácora cualquier error inesperado y devuelve HTTP 500 con
     * un mensaje genérico sin filtrar trazas internas al usuario final.
     *
     * @param excepcion excepción no controlada.
     * @return respuesta HTTP 500 genérica.
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 26-11-2026
     * Fecha modificación: 26-11-2026
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorRespuestaDto> responderErrorInterno(Exception excepcion) {
        log.error("Error inesperado en el subsistema de Inventario", excepcion);
        return crearRespuesta(HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocurrió un error interno en el subsistema de Inventario", Map.of());
    }

    /**
     * Construye el objeto ResponseEntity con ErrorRespuestaDto usando la hora
     * oficial de la Ciudad de México (GMT-6, regla 3.7).
     *
     * @param estado   código de estado HTTP correspondiente.
     * @param mensaje  descripción comprensible del error.
     * @param detalles mapa opcional con errores por campo.
     * @return respuesta HTTP lista para devolverse al cliente.
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 26-11-2026
     * Fecha modificación: 26-11-2026
     */
    private ResponseEntity<ErrorRespuestaDto> crearRespuesta(
            HttpStatus estado, String mensaje, Map<String, String> detalles) {
        ErrorRespuestaDto cuerpo = ErrorRespuestaDto.builder()
                .fechaHora(LocalDateTime.now(ZONA_HORARIA_MEXICO))
                .estado(estado.value())
                .error(estado.getReasonPhrase())
                .mensaje(mensaje)
                .detalles(detalles)
                .build();
        return ResponseEntity.status(estado).body(cuerpo);
    }
}