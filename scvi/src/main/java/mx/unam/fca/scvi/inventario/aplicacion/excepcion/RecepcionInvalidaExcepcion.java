package mx.unam.fca.scvi.inventario.aplicacion.excepcion;

import lombok.experimental.StandardException;

/**
 * Se lanza cuando una recepción incumple una regla de negocio (artículo
 * inactivo, fecha futura en horario GMT-6, lote o caducidad faltante o inválida).
 * Responsabilidad principal: producir una respuesta HTTP 400 (Bad Request).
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
public class RecepcionInvalidaExcepcion extends ReglaNegocioInventarioExcepcion {
}
