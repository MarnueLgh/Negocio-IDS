package mx.unam.fca.scvi.inventario.aplicacion.excepcion;

import lombok.experimental.StandardException;

/**
 * Se lanza cuando no existe un conteo físico con el identificador solicitado
 * (INV-10). Produce HTTP 404.

 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@StandardException
public class ConteoFisicoNoEncontradoExcepcion extends RecursoNoEncontradoExcepcion {
}
