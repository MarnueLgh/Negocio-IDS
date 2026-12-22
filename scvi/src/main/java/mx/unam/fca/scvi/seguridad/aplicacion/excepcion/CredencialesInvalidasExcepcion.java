package mx.unam.fca.scvi.seguridad.aplicacion.excepcion;

import lombok.experimental.StandardException;

/**
 * Excepción del subsistema de Seguridad.
 * Se lanza cuando el usuario o la contraseña son incorrectos, o el usuario está inactivo (HTTP 401). El mensaje no dice cuál de los dos falló, para no dar pistas.
 *
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@StandardException
public class CredencialesInvalidasExcepcion extends RuntimeException {
}
