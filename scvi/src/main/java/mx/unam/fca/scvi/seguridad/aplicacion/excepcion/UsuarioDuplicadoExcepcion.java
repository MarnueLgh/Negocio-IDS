package mx.unam.fca.scvi.seguridad.aplicacion.excepcion;

import lombok.experimental.StandardException;

/**
 * Excepción del subsistema de Seguridad.
 * Se lanza cuando se intenta registrar un nombre de usuario que ya existe (HTTP 409).
 *
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@StandardException
public class UsuarioDuplicadoExcepcion extends RuntimeException {
}
