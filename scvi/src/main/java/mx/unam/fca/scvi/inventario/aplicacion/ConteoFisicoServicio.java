package mx.unam.fca.scvi.inventario.aplicacion;

import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import mx.unam.fca.scvi.inventario.aplicacion.dto.ConteoFisicoRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.ConteoFisicoSolicitudDto;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.ConteoFisicoNoEncontradoExcepcion;
import mx.unam.fca.scvi.inventario.dominio.Articulo;
import mx.unam.fca.scvi.inventario.dominio.ConteoFisico;
import mx.unam.fca.scvi.inventario.dominio.Ubicacion;
import mx.unam.fca.scvi.inventario.infraestructura.IConteoFisicoRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

/**
 * Lógica de negocio del inventario físico (historia INV-10).
 * Reglas de negocio: el conteo se captura por artículo y ubicación (bodega o
 * almacén); el stock lógico es el que registra ExistenciaUbicacion en ese
 * momento; la diferencia es contado menos sistema (negativa = faltante).
 * El conteo no modifica existencias; la corrección se hace con INV-11.

 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@Service
@RequiredArgsConstructor
@Log4j2
public class ConteoFisicoServicio {

    private static final ZoneId ZONA_HORARIA_MEXICO = ZoneId.of("America/Mexico_City");

    private final IConteoFisicoRepositorio conteoRepositorio;
    private final ArticuloServicio articuloServicio;
    private final UbicacionServicio ubicacionServicio;
    private final ExistenciaUbicacionServicio existenciaUbicacionServicio;

    /**
     * Captura un conteo físico y calcula la diferencia contra el sistema.
     *
     * @param solicitud artículo, ubicación, cantidad contada y encargado.
     * @return conteo guardado con stock físico, lógico y diferencia.

     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 10-12-2026
     * Fecha modificación: 10-12-2026
     */
    @Transactional
    public ConteoFisicoRespuestaDto registrarConteo(ConteoFisicoSolicitudDto solicitud) {
        Articulo articulo = articuloServicio.obtenerEntidadArticulo(solicitud.getArticuloId());
        Ubicacion ubicacion = ubicacionServicio.resolver(solicitud.getBodegaId(), solicitud.getAlmacenId());
        int cantidadSistema = existenciaUbicacionServicio.consultar(articulo.getArticuloId(), ubicacion);
        int diferencia = solicitud.getCantidadContada() - cantidadSistema;

        ConteoFisico conteo = conteoRepositorio.save(ConteoFisico.builder()
                .articulo(articulo)
                .bodega(ubicacion.bodega())
                .almacen(ubicacion.almacen())
                .cantidadContada(solicitud.getCantidadContada())
                .cantidadSistema(cantidadSistema)
                .diferencia(diferencia)
                .encargado(solicitud.getEncargado().trim())
                .fechaConteo(solicitud.getFechaConteo())
                .observaciones(solicitud.getObservaciones() == null ? null : solicitud.getObservaciones().trim())
                .fechaRegistro(LocalDateTime.now(ZONA_HORARIA_MEXICO))
                .build());
        if (diferencia != 0) {
            log.warn("Conteo {}: diferencia de {} en el artículo {} ({}); corregir con un ajuste (INV-11)",
                    conteo.getConteoFisicoId(), diferencia, articulo.getArticuloId(), ubicacion.descripcion());
        }
        return ConteoFisicoRespuestaDto.crearDesdeEntidad(conteo);
    }

    /**
     * Lista conteos del más reciente al más antiguo, opcionalmente de un artículo.
     *
     * @param articuloId filtro opcional.
     * @return conteos encontrados.

     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 10-12-2026
     * Fecha modificación: 10-12-2026
     */
    @Transactional(readOnly = true)
    public List<ConteoFisicoRespuestaDto> listarConteos(Long articuloId) {
        List<ConteoFisico> conteos = articuloId == null
                ? conteoRepositorio.findAllByOrderByFechaRegistroDesc()
                : conteoRepositorio.findByArticuloArticuloIdOrderByFechaRegistroDesc(articuloId);
        return conteos.stream().map(ConteoFisicoRespuestaDto::crearDesdeEntidad).toList();
    }

    /**
     * Obtiene un conteo por su identificador.
     *
     * @param conteoFisicoId identificador.
     * @return conteo encontrado.
     * @throws ConteoFisicoNoEncontradoExcepcion si no existe (404).

     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 10-12-2026
     * Fecha modificación: 10-12-2026
     */
    @Transactional(readOnly = true)
    public ConteoFisicoRespuestaDto obtenerConteo(Long conteoFisicoId) {
        return conteoRepositorio.findById(conteoFisicoId)
                .map(ConteoFisicoRespuestaDto::crearDesdeEntidad)
                .orElseThrow(() -> new ConteoFisicoNoEncontradoExcepcion(
                        "No existe un conteo físico con id " + conteoFisicoId));
    }
}
