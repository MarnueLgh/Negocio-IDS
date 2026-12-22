package mx.unam.fca.scvi.inventario.dominio;

/**
 * Tipos de ajuste de inventario permitidos para corregir discrepancias de stock
 * en bodega (historia INV-11).
 * Responsabilidad principal: Definir el sentido de la operación sobre las
 * existencias del artículo.
 * Regla de negocio: La cantidad del ajuste siempre se captura como un entero
 * positivo; INCREMENTO suma la cantidad a las existencias actuales cuando el
 * conteo físico supera al sistema, y DECREMENTO la resta cuando el conteo físico
 * es menor (sin permitir existencias negativas).
 *
 * @author Islas López Isis Jezabel Equipo 1
 *
 * Fecha creación: 01-12-2026
 *
 * Fecha modificación: 08-12-2026
 */
public enum TipoAjuste {
    INCREMENTO,
    DECREMENTO
}
