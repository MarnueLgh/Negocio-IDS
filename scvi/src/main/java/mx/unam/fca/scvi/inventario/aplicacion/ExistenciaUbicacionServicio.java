package mx.unam.fca.scvi.inventario.aplicacion;

import lombok.RequiredArgsConstructor;
import mx.unam.fca.scvi.inventario.aplicacion.dto.ExistenciaUbicacionRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.ExistenciasInsuficientesExcepcion;
import mx.unam.fca.scvi.inventario.dominio.Articulo;
import mx.unam.fca.scvi.inventario.dominio.ExistenciaUbicacion;
import mx.unam.fca.scvi.inventario.dominio.Ubicacion;
import mx.unam.fca.scvi.inventario.infraestructura.IExistenciaUbicacionRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Maneja las existencias por ubicación (bodega o almacén). Lo usan las
 * recepciones (INV-07), los traspasos (INV-09) y el inventario físico (INV-10).

 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@Service
@RequiredArgsConstructor
public class ExistenciaUbicacionServicio {

    private final IExistenciaUbicacionRepositorio existenciaRepositorio;

    /**
     * Unidades de un artículo en una ubicación; 0 si nunca ha tenido.
     *
     * @param articuloId artículo.
     * @param ubicacion  bodega o almacén.
     * @return unidades registradas.

     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 10-12-2026
     * Fecha modificación: 10-12-2026
     */
    @Transactional(readOnly = true)
    public int consultar(Long articuloId, Ubicacion ubicacion) {
        return buscar(articuloId, ubicacion).map(ExistenciaUbicacion::getCantidad).orElse(0);
    }

    /**
     * Suma unidades en una ubicación; crea el registro si no existía.
     *
     * @param articulo  artículo.
     * @param ubicacion bodega o almacén.
     * @param cantidad  unidades a sumar.
     * @return unidades después de sumar.

     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 10-12-2026
     * Fecha modificación: 10-12-2026
     */
    @Transactional
    public int sumar(Articulo articulo, Ubicacion ubicacion, int cantidad) {
        ExistenciaUbicacion existencia = buscar(articulo.getArticuloId(), ubicacion)
                .orElseGet(() -> ExistenciaUbicacion.builder()
                        .articulo(articulo)
                        .bodega(ubicacion.bodega())
                        .almacen(ubicacion.almacen())
                        .cantidad(0)
                        .build());
        existencia.setCantidad(existencia.getCantidad() + cantidad);
        return existenciaRepositorio.save(existencia).getCantidad();
    }

    /**
     * Descuenta unidades de una ubicación sin dejarla en negativo.
     *
     * @param articuloId artículo.
     * @param ubicacion  bodega o almacén.
     * @param cantidad   unidades a descontar.
     * @return unidades que quedan.
     * @throws ExistenciasInsuficientesExcepcion si no alcanza (400).

     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 10-12-2026
     * Fecha modificación: 10-12-2026
     */
    @Transactional
    public int descontar(Long articuloId, Ubicacion ubicacion, int cantidad) {
        ExistenciaUbicacion existencia = buscar(articuloId, ubicacion)
                .orElseThrow(() -> new ExistenciasInsuficientesExcepcion("No hay existencias del artículo "
                        + articuloId + " en " + ubicacion.descripcion()));
        int disponibles = existencia.getCantidad();
        if (existenciaRepositorio.descontar(existencia.getExistenciaUbicacionId(), cantidad) == 0) {
            throw new ExistenciasInsuficientesExcepcion("En " + ubicacion.descripcion() + " solo hay "
                    + disponibles + " unidades del artículo " + articuloId + " y se pidieron " + cantidad);
        }
        return disponibles - cantidad;
    }

    /**
     * Existencias de un artículo en todas sus ubicaciones.
     *
     * @param articuloId artículo.
     * @return lista por ubicación.

     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 10-12-2026
     * Fecha modificación: 10-12-2026
     */
    @Transactional(readOnly = true)
    public List<ExistenciaUbicacionRespuestaDto> listarPorArticulo(Long articuloId) {
        return existenciaRepositorio.findByArticuloArticuloId(articuloId).stream()
                .map(ExistenciaUbicacionRespuestaDto::crearDesdeEntidad)
                .toList();
    }

    private Optional<ExistenciaUbicacion> buscar(Long articuloId, Ubicacion ubicacion) {
        return ubicacion.bodega() != null
                ? existenciaRepositorio.findByArticuloArticuloIdAndBodegaBodegaId(articuloId, ubicacion.bodega().getBodegaId())
                : existenciaRepositorio.findByArticuloArticuloIdAndAlmacenAlmacenId(articuloId, ubicacion.almacen().getAlmacenId());
    }

    /**
     * Descuenta de una ubicación lo que alcance, sin fallar. Lo usan los
     * ajustes de INV-11 en registros anteriores a INV-09, donde la bodega
     * puede no tener registrado todo lo que el artículo tiene en total.
     *
     * @param articuloId artículo.
     * @param ubicacion  bodega o almacén.
     * @param cantidad   unidades a descontar.
     * @return unidades que sí se descontaron.
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 10-12-2026
     * Fecha modificación: 10-12-2026
     */
    @Transactional
    public int descontarDisponible(Long articuloId, Ubicacion ubicacion, int cantidad) {
        Optional<ExistenciaUbicacion> existencia = buscar(articuloId, ubicacion);
        if (existencia.isEmpty() || existencia.get().getCantidad() == 0) {
            return 0;
        }
        int aDescontar = Math.min(cantidad, existencia.get().getCantidad());
        existenciaRepositorio.descontar(existencia.get().getExistenciaUbicacionId(), aDescontar);
        return aDescontar;
    }
}
