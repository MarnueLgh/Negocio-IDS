package mx.unam.fca.scvi.seguridad.dominio;

/**
 * Subsistemas del SCVI a los que puede pertenecer un perfil de usuario.
 * Responsabilidad principal: limitar a qué parte del sistema tiene acceso
 * cada perfil. Cada equipo registra los perfiles de su propio subsistema.
 *
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
public enum Subsistema {
    COMPRAS,
    VENTAS,
    INVENTARIO,
    SEGURIDAD
}
