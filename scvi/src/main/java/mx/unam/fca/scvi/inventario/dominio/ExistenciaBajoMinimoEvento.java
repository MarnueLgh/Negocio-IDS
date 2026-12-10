package mx.unam.fca.scvi.inventario.dominio;

/**
 * Hecho del dominio: un artículo quedó con existencias por debajo de su
 * mínimo (historia INV-14). Se publica en proceso con el publicador de
 * eventos de Spring; quien lo publica no sabe quién lo escucha.
 *
 * @param articuloId         artículo afectado.
 * @param nombreArticulo     nombre del artículo, para el aviso.
 * @param existencias        existencias después del movimiento.
 * @param existenciasMinimas mínimo configurado del artículo.
 * @param origen             movimiento que lo provocó (AJUSTE, VENTA).
 *
 * @author González de Santiago Zurisadai Equipo 1
 * @author Islas López Isis Jezabel Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
public record ExistenciaBajoMinimoEvento(Long articuloId, String nombreArticulo, int existencias,
                                         int existenciasMinimas, String origen) {
}
