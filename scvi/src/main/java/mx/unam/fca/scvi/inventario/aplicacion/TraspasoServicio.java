package mx.unam.fca.scvi.inventario.aplicacion;

import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import mx.unam.fca.scvi.inventario.aplicacion.dto.TraspasoRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.TraspasoSolicitudDto;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.ExistenciasInsuficientesExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.ReglaNegocioInventarioExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.TraspasoNoEncontradoExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.UbicacionInvalidaExcepcion;
import mx.unam.fca.scvi.inventario.dominio.Almacen;
import mx.unam.fca.scvi.inventario.dominio.Articulo;
import mx.unam.fca.scvi.inventario.dominio.Traspaso;
import mx.unam.fca.scvi.inventario.dominio.Ubicacion;
import mx.unam.fca.scvi.inventario.infraestructura.ITraspasoRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

/**
 * Lógica de negocio de los traspasos entre ubicaciones (historia INV-09).
 * Reglas de negocio: el artículo debe estar activo; el origen es una bodega
 * o un almacén y el destino un almacén distinto; no se traspasa más de lo
 * que hay en el origen; el descuento y la suma se hacen en la misma
 * transacción, así que si algo falla no se mueve nada. El total del
 * artículo (Articulo.existencias) no cambia porque la mercancía solo se mueve.

 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@Service
@RequiredArgsConstructor
@Log4j2
public class TraspasoServicio {

    private static final ZoneId ZONA_HORARIA_MEXICO = ZoneId.of("America/Mexico_City");

    private final ITraspasoRepositorio traspasoRepositorio;
    private final ArticuloServicio articuloServicio;
    private final UbicacionServicio ubicacionServicio;
    private final ExistenciaUbicacionServicio existenciaUbicacionServicio;

    /**
     * Registra un traspaso y mueve las existencias de forma atómica.
     *
     * @param solicitud datos del traspaso.
     * @return traspaso guardado con las existencias que quedan en origen y destino.
     * @throws ReglaNegocioInventarioExcepcion   si el artículo está inactivo (400).
     * @throws UbicacionInvalidaExcepcion        si el origen no es único o es igual al destino (400).
     * @throws ExistenciasInsuficientesExcepcion si el origen no tiene suficiente (400).

     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 10-12-2026
     * Fecha modificación: 10-12-2026
     */
    @Transactional
    public TraspasoRespuestaDto registrarTraspaso(TraspasoSolicitudDto solicitud) {
        Articulo articulo = articuloServicio.obtenerEntidadArticulo(solicitud.getArticuloId());
        if (!Boolean.TRUE.equals(articulo.getActivo())) {
            throw new ReglaNegocioInventarioExcepcion(
                    "El artículo " + articulo.getArticuloId() + " está inactivo y no se puede traspasar");
        }
        Ubicacion origen = ubicacionServicio.resolver(solicitud.getBodegaOrigenId(), solicitud.getAlmacenOrigenId());
        Almacen almacenDestino = ubicacionServicio.buscarAlmacen(solicitud.getAlmacenDestinoId());
        if (origen.almacen() != null && origen.almacen().getAlmacenId().equals(almacenDestino.getAlmacenId())) {
            throw new UbicacionInvalidaExcepcion("El almacén origen y el destino no pueden ser el mismo");
        }
        Ubicacion destino = new Ubicacion(null, almacenDestino);

        int quedanOrigen = existenciaUbicacionServicio.descontar(articulo.getArticuloId(), origen, solicitud.getCantidad());
        int quedanDestino = existenciaUbicacionServicio.sumar(articulo, destino, solicitud.getCantidad());

        Traspaso traspaso = traspasoRepositorio.save(Traspaso.builder()
                .articulo(articulo)
                .bodegaOrigen(origen.bodega())
                .almacenOrigen(origen.almacen())
                .almacenDestino(almacenDestino)
                .cantidad(solicitud.getCantidad())
                .fechaTraspaso(solicitud.getFechaTraspaso())
                .encargado(solicitud.getEncargado().trim())
                .motivo(solicitud.getMotivo().trim())
                .fechaRegistro(LocalDateTime.now(ZONA_HORARIA_MEXICO))
                .build());
        log.info("Traspaso {}: {} unidades del artículo {} de {} a {}", traspaso.getTraspasoId(),
                solicitud.getCantidad(), articulo.getArticuloId(), origen.descripcion(), destino.descripcion());
        return TraspasoRespuestaDto.crearDesdeEntidad(traspaso).toBuilder()
                .existenciasOrigen(quedanOrigen)
                .existenciasDestino(quedanDestino)
                .build();
    }

    /**
     * Lista los traspasos del más reciente al más antiguo.
     *
     * @return traspasos registrados.

     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 10-12-2026
     * Fecha modificación: 10-12-2026
     */
    @Transactional(readOnly = true)
    public List<TraspasoRespuestaDto> listarTraspasos() {
        return traspasoRepositorio.findAllByOrderByFechaRegistroDesc().stream()
                .map(TraspasoRespuestaDto::crearDesdeEntidad)
                .toList();
    }

    /**
     * Obtiene un traspaso por su identificador.
     *
     * @param traspasoId identificador.
     * @return traspaso encontrado.
     * @throws TraspasoNoEncontradoExcepcion si no existe (404).

     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 10-12-2026
     * Fecha modificación: 10-12-2026
     */
    @Transactional(readOnly = true)
    public TraspasoRespuestaDto obtenerTraspaso(Long traspasoId) {
        return traspasoRepositorio.findById(traspasoId)
                .map(TraspasoRespuestaDto::crearDesdeEntidad)
                .orElseThrow(() -> new TraspasoNoEncontradoExcepcion("No existe un traspaso con id " + traspasoId));
    }
}
