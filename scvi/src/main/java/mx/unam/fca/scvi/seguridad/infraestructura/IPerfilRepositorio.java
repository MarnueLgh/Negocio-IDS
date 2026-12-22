package mx.unam.fca.scvi.seguridad.infraestructura;

import mx.unam.fca.scvi.seguridad.dominio.Perfil;
import mx.unam.fca.scvi.seguridad.dominio.Subsistema;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Acceso a datos de la tabla Perfil.
 *
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@Repository
public interface IPerfilRepositorio extends JpaRepository<Perfil, Long> {

    boolean existsByNombre(String nombre);

    List<Perfil> findBySubsistema(Subsistema subsistema);
}
