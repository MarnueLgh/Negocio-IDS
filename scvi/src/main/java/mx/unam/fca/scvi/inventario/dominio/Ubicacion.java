package mx.unam.fca.scvi.inventario.dominio;

/**
 * Lugar físico del inventario: una bodega o un almacén, nunca los dos
 * (historias INV-03, INV-09 e INV-10). No es entidad; solo agrupa la
 * referencia ya validada para no repetir la regla en cada servicio.
 *
 * @param bodega  bodega, o null si la ubicación es un almacén.
 * @param almacen almacén, o null si la ubicación es una bodega.

 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
public record Ubicacion(Bodega bodega, Almacen almacen) {

    /**
     * Texto legible de la ubicación para respuestas y bitácora.
     *
     * @return por ejemplo "Bodega Central" o "Almacén Sur".
     */
    public String descripcion() {
        return bodega != null ? "Bodega " + bodega.getNombre() : "Almacén " + almacen.getNombre();
    }
}
