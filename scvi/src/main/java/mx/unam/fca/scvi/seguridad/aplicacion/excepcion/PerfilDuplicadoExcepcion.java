package mx.unam.fca.scvi.seguridad.aplicacion.excepcion;

import lombok.experimental.StandardException;

/**
 * Excepción del subsistema de Seguridad.
 * Se lanza cuando se intenta registrar un perfil con un nombre que ya existe (HTTP 409).
 *
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@StandardException
public class PerfilDuplicadoExcepcion extends RuntimeException {
}
