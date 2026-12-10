package mx.unam.fca.scvi.inventario.infraestructura;

import mx.unam.fca.scvi.inventario.dominio.AjusteInventario;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Contrato de acceso a datos de la tabla AjusteInventario (historia INV-11).
 * Responsabilidad principal: persistir y consultar los movimientos auditables
 * de ajuste de existencias cargando su artículo y su bodega mediante
 * EntityGraph para evitar consultas N+1.
 *
 * @author Islas López Isis Jezabel Equipo 1
 *
 * Fecha creación: 01-12-2026
 *
 * Fecha modificación: 08-12-2026
 */
public interface IAjusteInventarioRepositorio extends JpaRepository<AjusteInventario, Long> {

    /**
     * Lista todos los ajustes ordenados del más reciente al más antiguo junto
     * con su artículo y bodega asociados. El nombre está en inglés por ser una
     * consulta derivada de Spring Data (regla 4.7.1).
     *
     * @return lista de ajustes ordenados descendentemente por fecha y folio.
     * @author Islas López Isis Jezabel Equipo 1
     *
     * Fecha creación: 01-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @EntityGraph(attributePaths = {"articulo", "bodega"})
    List<AjusteInventario> findAllByOrderByFechaAjusteDescAjusteIdDesc();

    /**
     * Lista los ajustes realizados a un artículo específico ordenados del más
     * reciente al más antiguo junto con su artículo y bodega asociados. El
     * nombre está en inglés por ser una consulta derivada de Spring Data
     * (regla 4.7.1).
     *
     * @param articuloId identificador del artículo consultado.
     * @return historial de ajustes del artículo indicado.
     * @author Islas López Isis Jezabel Equipo 1
     *
     * Fecha creación: 01-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @EntityGraph(attributePaths = {"articulo", "bodega"})
    List<AjusteInventario> findByArticuloArticuloIdOrderByFechaAjusteDescAjusteIdDesc(Long articuloId);

    /**
     * Busca un ajuste por su identificador cargando su artículo y bodega. El
     * nombre está en inglés porque sobrescribe el método de JpaRepository
     * (regla 4.7.1).
     *
     * @param ajusteId identificador del ajuste.
     * @return ajuste encontrado o vacío si no existe.
     * @author Islas López Isis Jezabel Equipo 1
     *
     * Fecha creación: 01-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Override
    @EntityGraph(attributePaths = {"articulo", "bodega"})
    Optional<AjusteInventario> findById(Long ajusteId);
}
