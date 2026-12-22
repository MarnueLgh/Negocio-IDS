package mx.unam.fca.scvi.inventario.aplicacion.excepcion;

import lombok.experimental.StandardException;

/**
 * Excepción base del subsistema de Inventario para violaciones a reglas de
 * negocio.
 * Responsabilidad principal: unificar las respuestas HTTP 400 (Bad Request)
 * cuando una operación incumple alguna validación de negocio del inventario.
 *
 * @author González Saucedo Oscar Equipo 1
 * @author Islas López Isis Jezabel Equipo 1
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 26-11-2026
 * Fecha modificación: 06-12-2026
 */
@StandardException
public class ReglaNegocioInventarioExcepcion extends RuntimeException {
}
