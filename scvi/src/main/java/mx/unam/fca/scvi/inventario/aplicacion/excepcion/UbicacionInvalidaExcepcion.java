package mx.unam.fca.scvi.inventario.aplicacion.excepcion;

import lombok.experimental.StandardException;

/**
 * Se lanza cuando la solicitud no indica exactamente una ubicación (bodega o almacén). Produce HTTP 400.

 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@StandardException
public class UbicacionInvalidaExcepcion extends ReglaNegocioInventarioExcepcion {
}
