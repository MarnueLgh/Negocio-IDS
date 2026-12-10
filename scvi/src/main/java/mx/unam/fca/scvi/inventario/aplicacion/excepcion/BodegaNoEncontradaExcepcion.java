package mx.unam.fca.scvi.inventario.aplicacion.excepcion;

import lombok.experimental.StandardException;

/**
 * Se lanza cuando no existe la bodega solicitada en una consulta o recepción.
 * Responsabilidad principal: producir una respuesta HTTP 404 (Not Found)
 * cuando el identificador de bodega no existe.
 *
 * @author Olvera Ramírez Anuar Manuel Equipo 3
 * @author González Saucedo Oscar Equipo 1
 * @author Islas López Isis Jezabel Equipo 1
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 09-11-2026
 * Fecha modificación: 06-12-2026
 */
@StandardException
public class BodegaNoEncontradaExcepcion extends RecursoNoEncontradoExcepcion {
}
