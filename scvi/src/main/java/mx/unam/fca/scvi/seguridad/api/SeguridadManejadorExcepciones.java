package mx.unam.fca.scvi.seguridad.api;

import mx.unam.fca.scvi.seguridad.aplicacion.excepcion.AccesoDenegadoExcepcion;
import mx.unam.fca.scvi.seguridad.aplicacion.excepcion.CredencialesInvalidasExcepcion;
import mx.unam.fca.scvi.seguridad.aplicacion.excepcion.PerfilDuplicadoExcepcion;
import mx.unam.fca.scvi.seguridad.aplicacion.excepcion.PerfilNoEncontradoExcepcion;
import mx.unam.fca.scvi.seguridad.aplicacion.excepcion.UsuarioDuplicadoExcepcion;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Manejador de excepciones acotado al subsistema de Seguridad.
 * Responsabilidad principal: convertir cada excepción en una respuesta HTTP
 * con un mensaje claro, sin mostrar el stack trace (regla 19).
 *
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@RestControllerAdvice(basePackages = "mx.unam.fca.scvi.seguridad")
public class SeguridadManejadorExcepciones {

    /**
     * Responde HTTP 409 cuando el usuario o el perfil ya existen.
     *
     * @param excepcion excepción lanzada por el servicio o por la validación.
     * @return respuesta con el estado y el mensaje.
     * @author González de Santiago Zurisadai Equipo 1
     */
    @ExceptionHandler({UsuarioDuplicadoExcepcion.class, PerfilDuplicadoExcepcion.class})
    public ResponseEntity<Map<String, Object>> responderDuplicado(RuntimeException excepcion) {
        return crearRespuesta(HttpStatus.CONFLICT, excepcion.getMessage());
    }

    /**
     * Responde HTTP 404 cuando el perfil indicado no existe.
     *
     * @param excepcion excepción lanzada por el servicio o por la validación.
     * @return respuesta con el estado y el mensaje.
     * @author González de Santiago Zurisadai Equipo 1
     */
    @ExceptionHandler(PerfilNoEncontradoExcepcion.class)
    public ResponseEntity<Map<String, Object>> responderNoEncontrado(PerfilNoEncontradoExcepcion excepcion) {
        return crearRespuesta(HttpStatus.NOT_FOUND, excepcion.getMessage());
    }

    /**
     * Responde HTTP 401 cuando las credenciales son incorrectas.
     *
     * @param excepcion excepción lanzada por el servicio o por la validación.
     * @return respuesta con el estado y el mensaje.
     * @author González de Santiago Zurisadai Equipo 1
     */
    @ExceptionHandler(CredencialesInvalidasExcepcion.class)
    public ResponseEntity<Map<String, Object>> responderNoAutorizado(CredencialesInvalidasExcepcion excepcion) {
        return crearRespuesta(HttpStatus.UNAUTHORIZED, excepcion.getMessage());
    }

    /**
     * Responde HTTP 403 cuando el perfil no tiene acceso al subsistema.
     *
     * @param excepcion excepción lanzada por el servicio o por la validación.
     * @return respuesta con el estado y el mensaje.
     * @author González de Santiago Zurisadai Equipo 1
     */
    @ExceptionHandler(AccesoDenegadoExcepcion.class)
    public ResponseEntity<Map<String, Object>> responderProhibido(AccesoDenegadoExcepcion excepcion) {
        return crearRespuesta(HttpStatus.FORBIDDEN, excepcion.getMessage());
    }

    /**
     * Responde HTTP 400 con el detalle de los campos inválidos.
     *
     * @param excepcion excepción lanzada por el servicio o por la validación.
     * @return respuesta con el estado y el mensaje.
     * @author González de Santiago Zurisadai Equipo 1
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> responderDatosInvalidos(MethodArgumentNotValidException excepcion) {
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("estado", HttpStatus.BAD_REQUEST.value());
        cuerpo.put("mensaje", "Los datos enviados no son válidos");
        Map<String, String> errores = new LinkedHashMap<>();
        for (FieldError error : excepcion.getBindingResult().getFieldErrors()) {
            errores.put(error.getField(), error.getDefaultMessage());
        }
        cuerpo.put("detalles", errores);
        return ResponseEntity.badRequest().body(cuerpo);
    }

    private ResponseEntity<Map<String, Object>> crearRespuesta(HttpStatus estado, String mensaje) {
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("estado", estado.value());
        cuerpo.put("mensaje", mensaje);
        return ResponseEntity.status(estado).body(cuerpo);
    }
}
