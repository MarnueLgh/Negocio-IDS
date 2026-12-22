package mx.unam.fca.scvi.inventario.aplicacion.excepcion;

import lombok.experimental.StandardException;

/**
 * Se lanza cuando un ajuste de inventario incumple una regla de negocio, por
 * ejemplo una fecha futura o un decremento que deja existencias negativas
 * (HTTP 400).
 *
 * @author Islas López Isis Jezabel Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@StandardException
public class AjusteInvalidoExcepcion extends ReglaNegocioInventarioExcepcion {
}
