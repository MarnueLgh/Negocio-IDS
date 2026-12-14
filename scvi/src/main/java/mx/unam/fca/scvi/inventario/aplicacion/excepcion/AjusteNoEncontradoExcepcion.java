package mx.unam.fca.scvi.inventario.aplicacion.excepcion;

import lombok.experimental.StandardException;

/**
 * Indica que no existe un ajuste de inventario con el identificador
 * solicitado (historia INV-11).
 * Responsabilidad principal: señalar un ajuste inexistente para que la API
 * responda HTTP 404 (Not Found).
 *
 * @author Islas López Isis Jezabel Equipo 1
 *
 * Fecha creación: 01-12-2026
 *
 * Fecha modificación: 08-12-2026
 */
@StandardException
public class AjusteNoEncontradoExcepcion extends RecursoNoEncontradoExcepcion {
}
