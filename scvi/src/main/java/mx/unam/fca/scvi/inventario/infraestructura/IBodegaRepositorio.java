package mx.unam.fca.scvi.inventario.infraestructura;

import mx.unam.fca.scvi.inventario.dominio.Bodega;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Contrato de acceso a datos de la tabla Bodega (historias INV-01 e INV-07).
 * Responsabilidad principal: persistir y consultar las bodegas donde llega la
 * mercancía; Spring Data JPA genera la implementación.
 *
 * @author Olvera Ramírez Anuar Manuel Equipo 3
 * @author González Saucedo Oscar Equipo 1
 * @author Islas López Isis Jezabel Equipo 1
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 09-11-2026
 * Fecha modificación: 26-11-2026
 */
public interface IBodegaRepositorio extends JpaRepository<Bodega, Long> {

    /**
     * Comprueba si ya existe una bodega registrada con el nombre indicado sin
     * distinguir entre mayúsculas y minúsculas. El nombre está en inglés
     * porque Spring Data construye la consulta a partir de las palabras clave
     * del método (regla 4.7.1).
     *
     * @param nombre nombre de la bodega que se desea verificar.
     * @return true si ya existe una bodega con ese nombre; false en caso contrario.
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 26-11-2026
     * Fecha modificación: 26-11-2026
     */
    boolean existsByNombreIgnoreCase(String nombre);
}
