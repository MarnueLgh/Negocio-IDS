package mx.unam.fca.scvi.inventario.aplicacion.excepcion;

import lombok.experimental.StandardException;

/**
 * Se lanza cuando se intenta registrar una bodega con un nombre que ya existe
 * (historia INV-01).
 * Responsabilidad principal: garantizar la unicidad del nombre de bodega con
 * una respuesta HTTP 409 (Conflict).
 *
 * @author González Saucedo Oscar Equipo 1
 * @author Islas López Isis Jezabel Equipo 1
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 26-11-2026
 * Fecha modificación: 06-12-2026
 */
@StandardException
public class BodegaDuplicadaExcepcion extends RecursoDuplicadoExcepcion {
}
