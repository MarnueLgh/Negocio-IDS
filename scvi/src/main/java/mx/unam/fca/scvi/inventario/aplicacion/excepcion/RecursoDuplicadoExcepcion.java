package mx.unam.fca.scvi.inventario.aplicacion.excepcion;

import lombok.experimental.StandardException;

/**
 * Excepción base del subsistema de Inventario para registros duplicados.
 * Responsabilidad principal: unificar las respuestas HTTP 409 (Conflict)
 * cuando se intenta registrar un dato único que ya existe en el inventario.
 *
 * @author González Saucedo Oscar Equipo 1
 * @author Islas López Isis Jezabel Equipo 1
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 26-11-2026
 * Fecha modificación: 06-12-2026
 */
@StandardException
public class RecursoDuplicadoExcepcion extends RuntimeException {
}
