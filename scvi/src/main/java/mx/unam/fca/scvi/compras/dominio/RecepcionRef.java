package mx.unam.fca.scvi.compras.dominio;

import java.time.LocalDate;

/**
 * Recepción de mercancía registrada por Inventario. enBuenEstado indica si sumó existencias.
 *
 * Subsistema: Compras.
 *
 * @author Álvarez Aguilar Saúl Antonio Equipo 2
 * @author Pérez Flores Roberto Carlos Equipo 2
 * @author Pérez Muñoz Diego Equipo 2
 *
 * Fecha creación: 29-11-2026
 *
 * Fecha modificación: 15-12-2026
 *
 * Contacto en caso de fallos: Diego_prmz
 */
public record RecepcionRef(long recepcionId, long articuloId, int cantidad, LocalDate fechaRecepcion,
                           boolean enBuenEstado) {
}
