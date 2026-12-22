package mx.unam.fca.scvi.compras.aplicacion;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import mx.unam.fca.scvi.compras.dominio.ArticuloCompra;
import mx.unam.fca.scvi.compras.dominio.RecepcionRef;
import mx.unam.fca.scvi.inventario.aplicacion.ArticuloServicio;
import mx.unam.fca.scvi.inventario.aplicacion.InventarioAPI;
import mx.unam.fca.scvi.inventario.aplicacion.RecepcionServicio;
import mx.unam.fca.scvi.inventario.aplicacion.ReporteServicio;
import mx.unam.fca.scvi.inventario.aplicacion.dto.ArticuloRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.ArticuloSolicitudDto;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.RecursoDuplicadoExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.RecursoNoEncontradoExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.ReglaNegocioInventarioExcepcion;
import mx.unam.fca.scvi.inventario.dominio.EstadoMercancia;
import mx.unam.fca.scvi.ventas.common.NoEncontradoException;
import mx.unam.fca.scvi.ventas.common.ReglaNegocioException;
import mx.unam.fca.scvi.ventas.common.Reglas;
import org.springframework.stereotype.Service;

/**
 * Implementación de InventarioComprasGateway sobre lo que Inventario ofrece a los demás subsistemas
 * (InventarioAPI, ArticuloServicio, RecepcionServicio y ReporteServicio). Las excepciones de Inventario
 * se traducen a las de Compras para que la API responda con el mismo formato de error.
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
@Service
public class InventarioComprasLocalGateway implements InventarioComprasGateway {

    private final ArticuloServicio articuloServicio;
    private final RecepcionServicio recepcionServicio;
    private final ReporteServicio reporteServicio;
    private final InventarioAPI inventarioApi;

    public InventarioComprasLocalGateway(ArticuloServicio articuloServicio, RecepcionServicio recepcionServicio,
                                         ReporteServicio reporteServicio, InventarioAPI inventarioApi) {
        this.articuloServicio = articuloServicio;
        this.recepcionServicio = recepcionServicio;
        this.reporteServicio = reporteServicio;
        this.inventarioApi = inventarioApi;
    }

    @Override
    public List<ArticuloCompra> listar() {
        return articuloServicio.listarArticulos().stream().map(this::convertir).toList();
    }

    @Override
    public Optional<ArticuloCompra> buscarPorId(long articuloId) {
        try {
            return Optional.of(convertir(articuloServicio.obtenerArticulo(articuloId)));
        } catch (RecursoNoEncontradoExcepcion e) {
            return Optional.empty();
        }
    }

    @Override
    public List<ArticuloCompra> listarBajoStock() {
        return reporteServicio.listarArticulosBajoStock().stream().map(this::convertir).toList();
    }

    @Override
    public ArticuloCompra registrarArticulo(ArticuloSolicitudDto solicitud) {
        try {
            return convertir(articuloServicio.registrarArticulo(solicitud));
        } catch (RecursoDuplicadoExcepcion | ReglaNegocioInventarioExcepcion e) {
            throw new ReglaNegocioException(e.getMessage());
        }
    }

    @Override
    public Optional<RecepcionRef> buscarRecepcion(long recepcionId) {
        return recepcionServicio.listarRecepciones().stream()
                .filter(r -> r.getRecepcionId() == recepcionId)
                .map(r -> new RecepcionRef(r.getRecepcionId(), r.getArticuloId(), r.getCantidad(),
                        r.getFechaRecepcion(), r.getEstado() == EstadoMercancia.BUENO))
                .findFirst();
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

    private ArticuloCompra convertir(ArticuloRespuestaDto a) {
        return new ArticuloCompra(a.getArticuloId(), a.getCodigoBarras(), a.getNombre(), a.getProveedor(),
                a.getCosto() == null ? BigDecimal.ZERO : BigDecimal.valueOf(a.getCosto()),
                a.getExistencias(), a.getExistenciasMinimas(), a.getExistenciasMaximas(),
                Boolean.TRUE.equals(a.getActivo()));
    }
}
