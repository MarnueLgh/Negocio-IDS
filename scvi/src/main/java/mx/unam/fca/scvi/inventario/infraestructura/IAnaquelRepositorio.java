package mx.unam.fca.scvi.inventario.infraestructura;

import mx.unam.fca.scvi.inventario.dominio.Anaquel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Acceso a datos de la tabla Anaquel (INV-03).

 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@Repository
public interface IAnaquelRepositorio extends JpaRepository<Anaquel, Long> {

    boolean existsByBodegaBodegaIdAndPasilloIgnoreCaseAndEstanteIgnoreCase(Long bodegaId, String pasillo, String estante);

    boolean existsByAlmacenAlmacenIdAndPasilloIgnoreCaseAndEstanteIgnoreCase(Long almacenId, String pasillo, String estante);

    List<Anaquel> findByBodegaBodegaIdOrderByPasilloAscEstanteAsc(Long bodegaId);

    List<Anaquel> findByAlmacenAlmacenIdOrderByPasilloAscEstanteAsc(Long almacenId);
}
