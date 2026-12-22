package mx.unam.fca.scvi.inventario.aplicacion;

import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import mx.unam.fca.scvi.inventario.aplicacion.dto.BodegaRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.BodegaSolicitudDto;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.BodegaDuplicadaExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.BodegaNoEncontradaExcepcion;
import mx.unam.fca.scvi.inventario.dominio.Almacen;
import mx.unam.fca.scvi.inventario.dominio.Bodega;
import mx.unam.fca.scvi.inventario.infraestructura.IBodegaRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Lógica de negocio para la gestión de bodegas del subsistema de Inventario
 * (historia INV-01).
 * Responsabilidad principal: registrar y consultar las bodegas de recepción de
 * mercancía en la tabla Bodega mediante IBodegaRepositorio.
 * Reglas de negocio: el nombre de la bodega es único (sin distinguir mayúsculas
 * ni espacios extremos) y Bodega es una entidad independiente de Almacen.
 *
 * @author González Cruz Daniel Equipo 3
 * @author González Saucedo Oscar Equipo 1
 * @author Islas López Isis Jezabel Equipo 1
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 09-11-2026
 * Fecha modificación: 26-11-2026
 */
@Service
@RequiredArgsConstructor
@Log4j2
public class BodegaServicio {

    private final IBodegaRepositorio bodegaRepositorio;

    /**
     * Registra una nueva bodega en la tabla Bodega a partir de datos validados
     * por BodegaSolicitudDto. Verifica que el nombre no esté repetido.
     *
     * @param solicitud datos de la bodega que se desea registrar.
     * @return DTO de la bodega guardada con su bodegaId generado.
     * @throws BodegaDuplicadaExcepcion si ya existe una bodega con el mismo nombre.
     * @author González Cruz Daniel Equipo 3
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 09-11-2026
     * Fecha modificación: 26-11-2026
     */
    @Transactional
    public BodegaRespuestaDto registrarBodega(BodegaSolicitudDto solicitud) {
        String nombreNormalizado = solicitud.getNombre().trim();

        if (bodegaRepositorio.existsByNombreIgnoreCase(nombreNormalizado)) {
            throw new BodegaDuplicadaExcepcion(
                    "Ya existe una bodega registrada con el nombre " + nombreNormalizado);
        }

        Bodega bodega = Bodega.builder()
                .nombre(nombreNormalizado)
                .descripcion(solicitud.getDescripcion() == null ? null : solicitud.getDescripcion().trim())
                .build();

        Bodega bodegaGuardada = bodegaRepositorio.save(bodega);
        log.info("Bodega registrada con id {} y nombre {}",
                bodegaGuardada.getBodegaId(), bodegaGuardada.getNombre());
        return BodegaRespuestaDto.crearDesdeEntidad(bodegaGuardada);
    }

    /**
     * Lista todas las bodegas registradas en la tabla Bodega.
     *
     * @return lista de bodegas registradas; vacía si no hay ninguna.
     * @author González Cruz Daniel Equipo 3
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 09-11-2026
     * Fecha modificación: 26-11-2026
     */
    @Transactional(readOnly = true)
    public List<BodegaRespuestaDto> listarBodegas() {
        return bodegaRepositorio.findAll().stream()
                .map(BodegaRespuestaDto::crearDesdeEntidad)
                .toList();
    }

    /**
     * Obtiene una bodega registrada mediante su identificador único.
     *
     * @param bodegaId identificador único de la bodega a consultar.
     * @return DTO con los datos de la bodega encontrada.
     * @throws BodegaNoEncontradaExcepcion si no existe una bodega con ese
     *  identificador.
     * @author González Cruz Daniel Equipo 3
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 09-11-2026
     * Fecha modificación: 26-11-2026
     */
    @Transactional(readOnly = true)
    public BodegaRespuestaDto obtenerBodega(Long bodegaId) {
        Bodega bodega = bodegaRepositorio.findById(bodegaId)
                .orElseThrow(() -> new BodegaNoEncontradaExcepcion(
                        "No existe una bodega con id " + bodegaId));
        return BodegaRespuestaDto.crearDesdeEntidad(bodega);
    }
}
