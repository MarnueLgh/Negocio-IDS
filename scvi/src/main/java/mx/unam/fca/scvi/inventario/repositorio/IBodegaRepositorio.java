package mx.unam.fca.scvi.inventario.repositorio;

import mx.unam.fca.scvi.inventario.modelo.Bodega;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Contrato de acceso a datos de la tabla Bodega.
 * Responsabilidad principal: registrar las bodegas (INV-01) y consultar a
 * cuáles llega la mercancía (INV-07); Spring Data JPA genera la implementación.
 *
 * @author Olvera Ramírez Anuar Manuel Equipo 3
 * @author González Cruz Daniel Equipo 3
 *
 * Fecha creación: 09-11-2026
 *
 * Fecha modificación: 08-12-2026
 */
public interface IBodegaRepositorio extends JpaRepository<Bodega, Long> {

    /**
     * Comprueba si ya existe una bodega con el nombre indicado. Spring Data arma la consulta con el nombre del método.
     *
     * @param nombre nombre que se desea verificar.
     * @return true si la tabla Bodega ya tiene ese nombre.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    boolean existsByNombre(String nombre);
}
