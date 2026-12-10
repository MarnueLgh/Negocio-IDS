package mx.unam.fca.scvi.inventario.aplicacion.excepcion;

import lombok.experimental.StandardException;

/**
 * Se lanza cuando no existe un almacén de distribución con el identificador
 * solicitado (historia INV-02).
 * Responsabilidad principal: producir una respuesta HTTP 404 (Not Found).
 *
 * @author González Saucedo Oscar Equipo 1
 * @author Islas López Isis Jezabel Equipo 1
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 26-11-2026
 * Fecha modificación: 06-12-2026
 */
@StandardException
public class AlmacenNoEncontradoExcepcion extends RecursoNoEncontradoExcepcion {
}
