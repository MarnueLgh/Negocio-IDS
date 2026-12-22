package mx.unam.fca.scvi.compras.dominio;

/**
 * Ciclo de vida de una orden de compra: PENDIENTE (sin recepción), SURTIDA (con recepción de Inventario),
 * COMPRADA (compra registrada) o CANCELADA.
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
public enum EstadoOrden {
    PENDIENTE,
    SURTIDA,
    COMPRADA,
    CANCELADA
}
