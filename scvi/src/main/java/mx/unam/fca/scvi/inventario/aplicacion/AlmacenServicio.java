package mx.unam.fca.scvi.inventario.aplicacion;

import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import mx.unam.fca.scvi.inventario.aplicacion.dto.AlmacenRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.AlmacenSolicitudDto;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.AlmacenDuplicadoExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.AlmacenNoEncontradoExcepcion;
import mx.unam.fca.scvi.inventario.dominio.Almacen;
import mx.unam.fca.scvi.inventario.dominio.Bodega;
import mx.unam.fca.scvi.inventario.infraestructura.IAlmacenRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Lógica de negocio para la gestión de almacenes de distribución del
 * subsistema de Inventario (historia INV-02).
 * Responsabilidad principal: validar reglas de negocio, persistir y consultar
 * almacenes en la tabla Almacen mediante IAlmacenRepositorio.
 * Reglas de negocio: el nombre del almacén es único (sin distinguir mayúsculas
 * ni espacios extremos), todo almacén nace activo y es independiente de Bodega.
 *
 * @author González Cruz Daniel Equipo 3
 * @author González Saucedo Oscar Equipo 1
 * @author Islas López Isis Jezabel Equipo 1
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 07-11-2026
 * Fecha modificación: 26-11-2026
 */
@Service
@RequiredArgsConstructor
@Log4j2
public class AlmacenServicio {

    private final IAlmacenRepositorio almacenRepositorio;

    /**
     * Registra un nuevo almacén de distribución en la tabla Almacen a partir de
     * datos previamente validados por AlmacenSolicitudDto. Normaliza los textos
     * y verifica que no exista otro almacén con el mismo nombre.
     *
     * @param solicitud datos del almacén que se desea registrar.
     * @return DTO del almacén guardado con su almacenId generado.
     * @throws AlmacenDuplicadoExcepcion si ya existe un almacén con el mismo
     *                                   nombre.
     * @author González Cruz Daniel Equipo 3
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 07-11-2026
     * Fecha modificación: 26-11-2026
     */
    @Transactional
    public AlmacenRespuestaDto registrarAlmacen(AlmacenSolicitudDto solicitud) {
        String nombreNormalizado = solicitud.getNombre().trim();
        String direccionNormalizada = solicitud.getDireccion().trim();

        if (almacenRepositorio.existsByNombreIgnoreCase(nombreNormalizado)) {
            throw new AlmacenDuplicadoExcepcion(
                    "Ya existe un almacén registrado con el nombre " + nombreNormalizado);
        }

        Almacen almacen = Almacen.builder()
                .nombre(nombreNormalizado)
                .direccion(direccionNormalizada)
                .activo(true)
                .build();

        Almacen almacenGuardado = almacenRepositorio.save(almacen);
        log.info("Almacén registrado con id {} y nombre {}",
                almacenGuardado.getAlmacenId(), almacenGuardado.getNombre());
        return AlmacenRespuestaDto.crearDesdeEntidad(almacenGuardado);
    }

    /**
     * Lista todos los almacenes de distribución registrados en la tabla Almacen.
     *
     * @return lista de almacenes registrados; vacía si no hay ninguno.
     * @author González Cruz Daniel Equipo 3
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 07-11-2026
     * Fecha modificación: 26-11-2026
     */
    @Transactional(readOnly = true)
    public List<AlmacenRespuestaDto> listarAlmacenes() {
        return almacenRepositorio.findAll().stream()
                .map(AlmacenRespuestaDto::crearDesdeEntidad)
                .toList();
    }

    /**
     * Obtiene un almacén de distribución por su identificador único.
     *
     * @param almacenId identificador del almacén que se desea consultar.
     * @return DTO con los datos del almacén encontrado.
     * @throws AlmacenNoEncontradoExcepcion si no existe un almacén con ese
     *                                      identificador.
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 26-11-2026
     * Fecha modificación: 26-11-2026
     */
    @Transactional(readOnly = true)
    public AlmacenRespuestaDto obtenerAlmacen(Long almacenId) {
        Almacen almacen = almacenRepositorio.findById(almacenId)
                .orElseThrow(() -> new AlmacenNoEncontradoExcepcion(
                        "No existe un almacén con id " + almacenId));
        return AlmacenRespuestaDto.crearDesdeEntidad(almacen);
    }
}
