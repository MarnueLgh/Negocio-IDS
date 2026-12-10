package mx.unam.fca.scvi.inventario.infraestructura;

import mx.unam.fca.scvi.inventario.dominio.ExistenciaUbicacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Acceso a datos de la tabla ExistenciaUbicacion (INV-09 e INV-10).

 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@Repository
public interface IExistenciaUbicacionRepositorio extends JpaRepository<ExistenciaUbicacion, Long> {

    Optional<ExistenciaUbicacion> findByArticuloArticuloIdAndBodegaBodegaId(Long articuloId, Long bodegaId);

    Optional<ExistenciaUbicacion> findByArticuloArticuloIdAndAlmacenAlmacenId(Long articuloId, Long almacenId);

    List<ExistenciaUbicacion> findByArticuloArticuloId(Long articuloId);

    /**
     * Descuenta solo si alcanza, en una sola sentencia, para que dos traspasos
     * simultáneos no dejen la ubicación en negativo.
     *
     * @param existenciaUbicacionId registro a descontar.
     * @param cantidad              unidades a descontar.
     * @return 1 si se descontó, 0 si no alcanzaba.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE ExistenciaUbicacion e SET e.cantidad = e.cantidad - :cantidad "
            + "WHERE e.existenciaUbicacionId = :id AND e.cantidad >= :cantidad")
    int descontar(@Param("id") Long existenciaUbicacionId, @Param("cantidad") Integer cantidad);
}
