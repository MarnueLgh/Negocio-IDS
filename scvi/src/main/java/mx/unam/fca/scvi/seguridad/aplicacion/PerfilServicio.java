package mx.unam.fca.scvi.seguridad.aplicacion;

import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import mx.unam.fca.scvi.seguridad.aplicacion.dto.PerfilSolicitudDto;
import mx.unam.fca.scvi.seguridad.aplicacion.excepcion.PerfilDuplicadoExcepcion;
import mx.unam.fca.scvi.seguridad.aplicacion.excepcion.PerfilNoEncontradoExcepcion;
import mx.unam.fca.scvi.seguridad.dominio.Perfil;
import mx.unam.fca.scvi.seguridad.dominio.Subsistema;
import mx.unam.fca.scvi.seguridad.infraestructura.IPerfilRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Lógica de negocio de los perfiles de usuario.
 * Responsabilidad principal: registrar y consultar perfiles. Cada equipo
 * registra aquí los perfiles de su subsistema (por ejemplo COMPRADOR o
 * CAJERO) sin modificar el código de Seguridad.
 *
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@Service
@RequiredArgsConstructor
@Log4j2
public class PerfilServicio {

    private final IPerfilRepositorio perfilRepositorio;

    /**
     * Registra un perfil nuevo. El nombre se guarda en mayúsculas para evitar
     * duplicados como "almacenista" y "ALMACENISTA".
     *
     * @param solicitud datos del perfil.
     * @return perfil guardado.
     * @throws PerfilDuplicadoExcepcion si ya existe un perfil con ese nombre.
     * @author González de Santiago Zurisadai Equipo 1
     */
    @Transactional
    public Perfil registrarPerfil(PerfilSolicitudDto solicitud) {
        String nombre = solicitud.getNombre().trim().toUpperCase();
        if (perfilRepositorio.existsByNombre(nombre)) {
            throw new PerfilDuplicadoExcepcion("Ya existe el perfil " + nombre);
        }
        Perfil perfil = Perfil.builder()
                .nombre(nombre)
                .subsistema(solicitud.getSubsistema())
                .descripcion(solicitud.getDescripcion())
                .build();
        Perfil guardado = perfilRepositorio.save(perfil);
        log.info("Perfil {} registrado para el subsistema {}", guardado.getNombre(), guardado.getSubsistema());
        return guardado;
    }

    /**
     * Lista los perfiles. Si se indica un subsistema, solo regresa los de ese
     * subsistema.
     *
     * @param subsistema subsistema para filtrar; puede ser null.
     * @return lista de perfiles.
     * @author González de Santiago Zurisadai Equipo 1
     */
    @Transactional(readOnly = true)
    public List<Perfil> listarPerfiles(Subsistema subsistema) {
        if (subsistema == null) {
            return perfilRepositorio.findAll();
        }
        return perfilRepositorio.findBySubsistema(subsistema);
    }

    /**
     * Busca un perfil por su identificador.
     *
     * @param perfilId identificador del perfil.
     * @return perfil encontrado.
     * @throws PerfilNoEncontradoExcepcion si no existe.
     * @author González de Santiago Zurisadai Equipo 1
     */
    @Transactional(readOnly = true)
    public Perfil obtenerPerfil(Long perfilId) {
        return perfilRepositorio.findById(perfilId)
                .orElseThrow(() -> new PerfilNoEncontradoExcepcion("No existe el perfil con id " + perfilId));
    }
}
