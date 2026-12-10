package mx.unam.fca.scvi.inventario.infraestructura;

import mx.unam.fca.scvi.inventario.dominio.ConteoFisico;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Acceso a datos de la tabla ConteoFisico (INV-10).

 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@Repository
public interface IConteoFisicoRepositorio extends JpaRepository<ConteoFisico, Long> {

    List<ConteoFisico> findAllByOrderByFechaRegistroDesc();

    List<ConteoFisico> findByArticuloArticuloIdOrderByFechaRegistroDesc(Long articuloId);
}
