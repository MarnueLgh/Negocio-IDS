package mx.unam.fca.scvi.inventario.aplicacion.excepcion;

import lombok.experimental.StandardException;
import mx.unam.fca.scvi.inventario.dominio.Articulo;

/**
 * Indica que se intentó registrar un artículo con un código de barras que ya
 * existe en la tabla Articulo.
 * Responsabilidad principal: aplicar la regla de unicidad del código de
 * barras; produce una respuesta HTTP 409 (Conflict).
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
public class CodigoBarrasDuplicadoExcepcion extends RecursoDuplicadoExcepcion {
}
