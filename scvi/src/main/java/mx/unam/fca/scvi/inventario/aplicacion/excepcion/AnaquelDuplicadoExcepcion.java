package mx.unam.fca.scvi.inventario.aplicacion.excepcion;

import lombok.experimental.StandardException;

/**
 * Se lanza cuando ya existe un anaquel con el mismo pasillo y estante en la misma ubicación (INV-03). Produce HTTP 409.

 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@StandardException
public class AnaquelDuplicadoExcepcion extends RecursoDuplicadoExcepcion {
}
