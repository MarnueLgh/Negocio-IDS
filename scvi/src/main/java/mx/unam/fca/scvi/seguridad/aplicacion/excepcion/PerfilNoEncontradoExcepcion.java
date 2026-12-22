package mx.unam.fca.scvi.seguridad.aplicacion.excepcion;

import lombok.experimental.StandardException;

/**
 * Excepción del subsistema de Seguridad.
 * Se lanza cuando el perfil indicado no existe (HTTP 404).
 *
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@StandardException
public class PerfilNoEncontradoExcepcion extends RuntimeException {
}
