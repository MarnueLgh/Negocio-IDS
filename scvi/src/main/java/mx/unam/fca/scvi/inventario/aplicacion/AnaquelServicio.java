package mx.unam.fca.scvi.inventario.aplicacion;

import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import mx.unam.fca.scvi.inventario.aplicacion.dto.AnaquelRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.AnaquelSolicitudDto;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.AnaquelDuplicadoExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.AnaquelNoEncontradoExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.UbicacionInvalidaExcepcion;
import mx.unam.fca.scvi.inventario.dominio.Anaquel;
import mx.unam.fca.scvi.inventario.dominio.Ubicacion;
import mx.unam.fca.scvi.inventario.infraestructura.IAnaquelRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Lógica de negocio de los anaqueles (historia INV-03).
 * Reglas de negocio: un anaquel se asocia a pasillo y estante; pertenece a una
 * bodega o a un almacén (no a ambos); la ubicación debe existir antes; el
 * mismo pasillo y estante no se repite en la misma ubicación.

 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@Service
@RequiredArgsConstructor
@Log4j2
public class AnaquelServicio {

    private final IAnaquelRepositorio anaquelRepositorio;
    private final UbicacionServicio ubicacionServicio;

    /**
     * Registra un anaquel en una bodega o en un almacén.
     *
     * @param solicitud pasillo, estante y la ubicación.
     * @return anaquel guardado.
     * @throws UbicacionInvalidaExcepcion si no trae exactamente una ubicación (400).
     * @throws AnaquelDuplicadoExcepcion  si ya existe ese pasillo y estante ahí (409).

     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 10-12-2026
     * Fecha modificación: 10-12-2026
     */
    @Transactional
    public AnaquelRespuestaDto registrarAnaquel(AnaquelSolicitudDto solicitud) {
        Ubicacion ubicacion = ubicacionServicio.resolver(solicitud.getBodegaId(), solicitud.getAlmacenId());
        String pasillo = solicitud.getPasillo().trim().toUpperCase();
        String estante = solicitud.getEstante().trim().toUpperCase();

        boolean duplicado = ubicacion.bodega() != null
                ? anaquelRepositorio.existsByBodegaBodegaIdAndPasilloIgnoreCaseAndEstanteIgnoreCase(
                        ubicacion.bodega().getBodegaId(), pasillo, estante)
                : anaquelRepositorio.existsByAlmacenAlmacenIdAndPasilloIgnoreCaseAndEstanteIgnoreCase(
                        ubicacion.almacen().getAlmacenId(), pasillo, estante);
        if (duplicado) {
            throw new AnaquelDuplicadoExcepcion("Ya existe el pasillo " + pasillo + ", estante " + estante
                    + " en " + ubicacion.descripcion());
        }

        Anaquel anaquel = anaquelRepositorio.save(Anaquel.builder()
                .pasillo(pasillo)
                .estante(estante)
                .bodega(ubicacion.bodega())
                .almacen(ubicacion.almacen())
                .activo(true)
                .build());
        log.info("Anaquel {} registrado en {} (pasillo {}, estante {})",
                anaquel.getAnaquelId(), ubicacion.descripcion(), pasillo, estante);
        return AnaquelRespuestaDto.crearDesdeEntidad(anaquel);
    }

    /**
     * Lista anaqueles. Si llega bodegaId o almacenId filtra por esa ubicación.
     *
     * @param bodegaId  filtro opcional por bodega.
     * @param almacenId filtro opcional por almacén.
     * @return anaqueles encontrados.

     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 10-12-2026
     * Fecha modificación: 10-12-2026
     */
    @Transactional(readOnly = true)
    public List<AnaquelRespuestaDto> listarAnaqueles(Long bodegaId, Long almacenId) {
        List<Anaquel> anaqueles;
        if (bodegaId == null && almacenId == null) {
            anaqueles = anaquelRepositorio.findAll();
        } else {
            Ubicacion ubicacion = ubicacionServicio.resolver(bodegaId, almacenId);
            anaqueles = ubicacion.bodega() != null
                    ? anaquelRepositorio.findByBodegaBodegaIdOrderByPasilloAscEstanteAsc(bodegaId)
                    : anaquelRepositorio.findByAlmacenAlmacenIdOrderByPasilloAscEstanteAsc(almacenId);
        }
        return anaqueles.stream().map(AnaquelRespuestaDto::crearDesdeEntidad).toList();
    }

    /**
     * Obtiene un anaquel por su identificador.
     *
     * @param anaquelId identificador del anaquel.
     * @return anaquel encontrado.
     * @throws AnaquelNoEncontradoExcepcion si no existe (404).

     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 10-12-2026
     * Fecha modificación: 10-12-2026
     */
    @Transactional(readOnly = true)
    public AnaquelRespuestaDto obtenerAnaquel(Long anaquelId) {
        return anaquelRepositorio.findById(anaquelId)
                .map(AnaquelRespuestaDto::crearDesdeEntidad)
                .orElseThrow(() -> new AnaquelNoEncontradoExcepcion("No existe un anaquel con id " + anaquelId));
    }
}
