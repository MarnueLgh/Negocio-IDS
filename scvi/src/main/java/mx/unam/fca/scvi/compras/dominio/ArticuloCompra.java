package mx.unam.fca.scvi.compras.dominio;

import java.math.BigDecimal;

/**
 * Vista del artículo tal como lo ve Compras: existencias, límites y costo vienen de Inventario.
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
public record ArticuloCompra(long articuloId, String codigo, String nombre, String proveedor,
                             BigDecimal costo, int existencias, int existenciasMinimas,
                             int existenciasMaximas, boolean activo) {
}
