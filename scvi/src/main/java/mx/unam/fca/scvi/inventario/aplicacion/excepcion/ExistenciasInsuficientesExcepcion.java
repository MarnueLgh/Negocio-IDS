package mx.unam.fca.scvi.inventario.aplicacion.excepcion;

import lombok.experimental.StandardException;

/**
 * Se lanza cuando otro subsistema pide descontar más existencias de las que
 * tiene el artículo, por ejemplo al registrar una venta.
 *
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@StandardException
public class ExistenciasInsuficientesExcepcion extends ReglaNegocioInventarioExcepcion {
}
