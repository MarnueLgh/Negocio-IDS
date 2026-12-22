package mx.unam.fca.scvi.compras.aplicacion;

import java.util.List;
import java.util.Optional;
import mx.unam.fca.scvi.compras.dominio.ArticuloCompra;
import mx.unam.fca.scvi.compras.dominio.RecepcionRef;
import mx.unam.fca.scvi.inventario.aplicacion.dto.ArticuloSolicitudDto;

/**
 * Contrato síncrono de Compras con el subsistema de Inventario. Compras no calcula existencias ni escribe
 * artículos o recepciones por su cuenta: todo pasa por este contrato.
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
public interface InventarioComprasGateway {

    /** Todos los artículos de Inventario. */
    List<ArticuloCompra> listar();

    /** Busca por identificador. */
    Optional<ArticuloCompra> buscarPorId(long articuloId);

    /** Artículos activos cuyas existencias están en el mínimo o por debajo. */
    List<ArticuloCompra> listarBajoStock();

    /** Da de alta un artículo en Inventario. */
    ArticuloCompra registrarArticulo(ArticuloSolicitudDto solicitud);

    /** Busca una recepción. */
    Optional<RecepcionRef> buscarRecepcion(long recepcionId);

    /** Disminuye existencias (cancelaciones y devoluciones). Lanza ReglaNegocioException si quedarían negativas. */
    void descontar(long articuloId, int cantidad);
}
