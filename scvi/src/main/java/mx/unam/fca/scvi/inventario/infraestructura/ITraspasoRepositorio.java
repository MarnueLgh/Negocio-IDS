package mx.unam.fca.scvi.inventario.infraestructura;

import mx.unam.fca.scvi.inventario.dominio.Traspaso;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Acceso a datos de la tabla Traspaso (INV-09).

 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@Repository
public interface ITraspasoRepositorio extends JpaRepository<Traspaso, Long> {

    List<Traspaso> findAllByOrderByFechaRegistroDesc();
}
