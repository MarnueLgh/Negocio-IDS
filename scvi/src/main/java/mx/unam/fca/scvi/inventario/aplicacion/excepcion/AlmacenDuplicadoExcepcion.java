package mx.unam.fca.scvi.inventario.aplicacion.excepcion;

import lombok.experimental.StandardException;

/**
 * Se lanza cuando se intenta registrar un almacén con un nombre que ya existe
 * (HTTP 409).
 *
 * @author González Saucedo Oscar Equipo 1
 * @author Islas López Isis Jezabel Equipo 1
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@StandardException
public class AlmacenDuplicadoExcepcion extends RecursoDuplicadoExcepcion {
}
