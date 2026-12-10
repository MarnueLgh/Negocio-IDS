package mx.unam.fca.scvi.inventario.infraestructura;

import mx.unam.fca.scvi.inventario.dominio.HistorialPrecioCosto;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Contrato de acceso a datos de la tabla HistorialPrecioCosto (historias
 * INV-06 e INV-08).
 * Responsabilidad principal: persistir y consultar el historial de cambios de
 * precio y costo de los artículos cargando sus relaciones articulo y recepcion
 * mediante EntityGraph para evitar consultas N+1.
 *
 * @author González Saucedo Oscar Equipo 1
 * @author Islas López Isis Jezabel Equipo 1
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 08-12-2026
 *
 * Fecha modificación: 08-12-2026
 */
public interface IHistorialPrecioCostoRepositorio extends JpaRepository<HistorialPrecioCosto, Long> {

    /**
     * Lista el historial de cambios de precio y costo de un artículo específico
     * ordenados del más reciente al más antiguo. El nombre está en inglés por
     * ser una consulta derivada de Spring Data (regla 4.7.1).
     *
     * @param articuloId identificador único del artículo consultado.
     * @return lista de cambios históricos del artículo, del más reciente al más
     *         antiguo.
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @EntityGraph(attributePaths = {"articulo", "recepcion"})
    List<HistorialPrecioCosto> findByArticuloArticuloIdOrderByFechaCambioDescHistorialPrecioCostoIdDesc(
            Long articuloId);
}
