package mx.unam.fca.scvi.ventas.integracion;

import java.math.BigDecimal;
import java.util.Optional;
import mx.unam.fca.scvi.inventario.aplicacion.ArticuloServicio;
import mx.unam.fca.scvi.inventario.aplicacion.InventarioAPI;
import mx.unam.fca.scvi.inventario.aplicacion.dto.ArticuloRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.RecursoNoEncontradoExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.ReglaNegocioInventarioExcepcion;
import mx.unam.fca.scvi.ventas.common.NoEncontradoException;
import mx.unam.fca.scvi.ventas.common.ReglaNegocioException;
import mx.unam.fca.scvi.ventas.common.Reglas;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Implementación de InventarioGateway sobre lo que Inventario ofrece a los demás subsistemas. Las existencias
 * se descuentan con InventarioAPI dentro de la transacción de la venta: si Inventario rechaza el descuento,
 * la venta no se guarda, y si el artículo queda en su mínimo Inventario publica su alerta de bajo stock.
 * Los artículos se leen con ArticuloServicio; para Ventas el código del artículo es su codigoBarras.
 * Las excepciones de Inventario se traducen a las de Ventas para responder con el mismo formato de error.
 *
 * Reponer existencias al cancelar una venta sigue con una sentencia directa sobre Articulo porque
 * InventarioAPI todavía no ofrece una operación de entrada: el ajuste de Inventario pide una bodega
 * que la venta no conoce. Cuando Inventario la agregue, solo cambia el método reponer.
 *
 * Subsistema: Ventas.
 *
 * @author Álvarez Aguilar Saúl Antonio Equipo 2
 * @author Pérez Flores Roberto Carlos Equipo 2
 * @author Pérez Muñoz Diego Equipo 2
 *
 * Fecha creación: 15-11-2026
 *
 * Fecha modificación: 17-12-2026
 *
 * Contacto en caso de fallos: Diego_prmz
 */
@Repository
public class InventarioLocalGateway implements InventarioGateway {

    private final ArticuloServicio articuloServicio;
    private final InventarioAPI inventarioApi;
    private final JdbcTemplate jdbc;

    public InventarioLocalGateway(ArticuloServicio articuloServicio, InventarioAPI inventarioApi,
                                  JdbcTemplate jdbc) {
        this.articuloServicio = articuloServicio;
        this.inventarioApi = inventarioApi;
        this.jdbc = jdbc;
    }

    /** Solo se venden artículos activos del catálogo. */
    @Override
    public Optional<ArticuloRef> buscarPorCodigo(String codigo) {
        return articuloServicio.listarArticulos().stream()
                .filter(a -> Boolean.TRUE.equals(a.getActivo()) && a.getCodigoBarras().equals(codigo))
                .findFirst()
                .map(this::convertir);
    }

    @Override
    public Optional<ArticuloRef> buscarPorId(long articuloId) {
        try {
            return Optional.of(convertir(articuloServicio.obtenerArticulo(articuloId)));
        } catch (RecursoNoEncontradoExcepcion e) {
            return Optional.empty();
        }
    }

    @Override
    public void descontar(long articuloId, int cantidad) {
        Reglas.exigir(cantidad > 0, "La cantidad a descontar debe ser mayor a cero");
        try {
            inventarioApi.descontarExistencias(articuloId, cantidad);
        } catch (RecursoNoEncontradoExcepcion e) {
            throw new NoEncontradoException(e.getMessage());
        } catch (ReglaNegocioInventarioExcepcion e) {
            throw new ReglaNegocioException(e.getMessage());
        }
    }

    @Override
    public void reponer(long articuloId, int cantidad) {
        Reglas.exigir(cantidad > 0, "La cantidad a reponer debe ser mayor a cero");
        jdbc.update("UPDATE Articulo SET existencias = existencias + ? WHERE articuloId = ?",
                cantidad, articuloId);
    }

    private ArticuloRef convertir(ArticuloRespuestaDto a) {
        return new ArticuloRef(a.getArticuloId(), a.getCodigoBarras(), a.getNombre(),
                a.getPrecio() == null ? BigDecimal.ZERO : BigDecimal.valueOf(a.getPrecio()),
                a.getExistencias());
    }
}
