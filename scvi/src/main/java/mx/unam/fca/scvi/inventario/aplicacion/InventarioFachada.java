package mx.unam.fca.scvi.inventario.aplicacion;

import mx.unam.fca.scvi.inventario.dominio.Ubicacion;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.ArticuloNoEncontradoExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.ExistenciasInsuficientesExcepcion;
import mx.unam.fca.scvi.inventario.dominio.Articulo;
import mx.unam.fca.scvi.inventario.dominio.ExistenciaBajoMinimoEvento;
import mx.unam.fca.scvi.inventario.infraestructura.IArticuloRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementación de InventarioAPI (patrón Facade). Reúne en un solo punto
 * las operaciones que otros subsistemas necesitan y valida las reglas de
 * inventario antes de tocar la base de datos.
 *
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@Service
@RequiredArgsConstructor
@Log4j2
public class InventarioFachada implements InventarioAPI {

    private final IArticuloRepositorio articuloRepositorio;
    private final ApplicationEventPublisher publicadorEventos;
    private final UbicacionServicio ubicacionServicio;
    private final ExistenciaUbicacionServicio existenciaUbicacionServicio;

    @Override
    @Transactional(readOnly = true)
    public int consultarExistencias(Long articuloId) {
        return buscarArticuloActivo(articuloId).getExistencias();
    }

    @Override
    @Transactional
    public int descontarExistencias(Long articuloId, int cantidad) {
        if (cantidad <= 0) {
            throw new ExistenciasInsuficientesExcepcion("La cantidad a descontar debe ser mayor que cero");
        }
        Articulo articulo = buscarArticuloActivo(articuloId);
        if (articuloRepositorio.descontarExistencias(articuloId, cantidad) == 0) {
            throw new ExistenciasInsuficientesExcepcion("El artículo " + articuloId + " solo tiene "
                    + articulo.getExistencias() + " existencias y se pidieron " + cantidad);
        }

        int restantes = articulo.getExistencias() - cantidad;
        avisarSiQuedaBajoMinimo(articulo, restantes);
        log.info("Se descontaron {} unidades del artículo {}; quedan {}", cantidad, articuloId, restantes);
        return restantes;
    }

    @Override
    @Transactional
    public int registrarSalidaVenta(Long articuloId, Long almacenId, int cantidad) {
        if (cantidad <= 0) {
            throw new ExistenciasInsuficientesExcepcion("La cantidad vendida debe ser mayor que cero");
        }
        Articulo articulo = buscarArticuloActivo(articuloId);
        Ubicacion almacen = new Ubicacion(null, ubicacionServicio.buscarAlmacen(almacenId));
        existenciaUbicacionServicio.descontar(articuloId, almacen, cantidad);
        if (articuloRepositorio.descontarExistencias(articuloId, cantidad) == 0) {
            throw new ExistenciasInsuficientesExcepcion("El artículo " + articuloId + " solo tiene "
                    + articulo.getExistencias() + " existencias y se pidieron " + cantidad);
        }
        int restantes = articulo.getExistencias() - cantidad;
        avisarSiQuedaBajoMinimo(articulo, restantes);
        log.info("Venta: salida de {} unidades del artículo {} desde {}; quedan {} en total",
                cantidad, articuloId, almacen.descripcion(), restantes);
        return restantes;
    }

    /**
     * Publica la alerta de INV-14 si las existencias quedan en el mínimo o abajo.
     *
     * @param articulo  artículo afectado.
     * @param restantes existencias que quedan.
     */
    private void avisarSiQuedaBajoMinimo(Articulo articulo, int restantes) {
        if (articulo.getExistenciasMinimas() != null && restantes <= articulo.getExistenciasMinimas()) {
            publicadorEventos.publishEvent(new ExistenciaBajoMinimoEvento(articulo.getArticuloId(),
                    articulo.getNombre(), restantes, articulo.getExistenciasMinimas(), "VENTA"));
        }
    }

    private Articulo buscarArticuloActivo(Long articuloId) {
        return articuloRepositorio.findById(articuloId)
                .filter(articulo -> Boolean.TRUE.equals(articulo.getActivo()))
                .orElseThrow(() -> new ArticuloNoEncontradoExcepcion(
                        "No existe un artículo activo con id " + articuloId));
    }
}
