package mx.unam.fca.scvi.inventario.aplicacion.excepcion;

import lombok.experimental.StandardException;

/**
 * Indica que no existe un artículo con el identificador solicitado.
 * Responsabilidad principal: señalar un "ID artículo" inexistente; Spring la
 * convierte en una respuesta HTTP 404 (Not Found).
 *
 * @author Olvera Ramírez Anuar Manuel Equipo 3
 *
 * Fecha creación: 09-11-2026
 *
 * Fecha modificación: 09-11-2026
 */
@StandardException
public class ArticuloNoEncontradoExcepcion extends RecursoNoEncontradoExcepcion {
}
