package mx.unam.fca.scvi.inventario.infraestructura;

import mx.unam.fca.scvi.inventario.dominio.Articulo;
import mx.unam.fca.scvi.inventario.dominio.TipoAjuste;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

/**
 * Contrato de acceso a datos de la tabla Articulo (historias INV-04, INV-06,
 * INV-07, INV-08, INV-11 e INV-13).
 * Responsabilidad principal: proveer las operaciones de persistencia,
 * actualización atómica de existencias y consultas de reportes del catálogo de
 * artículos; Spring Data JPA genera la implementación.
 *
 * @author Olvera Ramírez Anuar Manuel Equipo 3
 * @author Islas López Isis Jezabel Equipo 1
 * @author González Saucedo Oscar Equipo 1
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 09-11-2026
 *
 * Fecha modificación: 08-12-2026
 */
public interface IArticuloRepositorio extends JpaRepository<Articulo, Long> {

    /**
     * Comprueba si ya existe un artículo con el código de barras indicado.
     * El nombre está en inglés porque Spring Data arma la consulta a partir de
     * las palabras clave del método (regla 4.7.1).
     *
     * @param codigoBarras código de barras que se desea verificar.
     * @return true si la tabla Articulo ya tiene ese código de barras.
     * @author Olvera Ramírez Anuar Manuel Equipo 3
     *
     * Fecha creación: 09-11-2026
     * Fecha modificación: 09-11-2026
     */
    boolean existsByCodigoBarras(String codigoBarras);

    /**
     * Suma la cantidad indicada a las existencias de un artículo en la tabla
     * Articulo con una sola sentencia UPDATE. La suma se hace en la base de
     * datos para que dos recepciones simultáneas del mismo artículo no se
     * pisen. Limpia el contexto de persistencia al finalizar para evitar datos
     * desactualizados en memoria dentro de la misma transacción.
     *
     * @param articuloId identificador del artículo cuyas existencias cambian.
     * @param cantidad   unidades que se suman; positiva en una recepción.
     * @return número de filas actualizadas: 1 si el artículo existe, 0 si no.
     * @author Olvera Ramírez Anuar Manuel Equipo 3
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     * Fecha creación: 09-11-2026
     * Fecha modificación: 26-11-2026
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Articulo a SET a.existencias = a.existencias + :cantidad WHERE a.articuloId = :articuloId")
    int sumarExistencias(@Param("articuloId") Long articuloId, @Param("cantidad") Integer cantidad);

    /**
     * Descuenta la cantidad indicada de las existencias de un artículo de forma
     * atómica en la base de datos solo si hay saldo suficiente, evitando que
     * ajustes o salidas concurrentes dejen las existencias en negativo
     * (historia INV-11).
     *
     * @param articuloId identificador del artículo cuyas existencias cambian.
     * @param cantidad   unidades positivas a descontar.
     * @return 1 si el descuento se aplicó; 0 si el artículo no existe o no
     *         tiene existencias suficientes.
     * @author Islas López Isis Jezabel Equipo 1
     *
     * Fecha creación: 01-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Articulo a SET a.existencias = a.existencias - :cantidad WHERE a.articuloId = :articuloId AND a.existencias >= :cantidad")
    int descontarExistencias(@Param("articuloId") Long articuloId, @Param("cantidad") Integer cantidad);

    /**
     * Actualiza únicamente el precio y el costo de un artículo sin tocar sus
     * existencias ni ningún otro campo (historia INV-06). Debe llamarse dentro
     * de una transacción junto con el guardado del historial.
     *
     * @param articuloId identificador del artículo que se actualiza.
     * @param precio     nuevo precio de venta (no negativo).
     * @param costo      nuevo costo unitario (no negativo).
     * @return número de filas actualizadas: 1 si el artículo existe, 0 si no.
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Articulo a SET a.precio = :precio, a.costo = :costo WHERE a.articuloId = :articuloId")
    int actualizarPrecioYCosto(@Param("articuloId") Long articuloId,
                               @Param("precio") Double precio,
                               @Param("costo") Double costo);

    /**
     * Actualiza únicamente el costo de un artículo cuando una recepción de
     * mercancía llega con un costo distinto al actual (historia INV-08).
     *
     * @param articuloId identificador del artículo cuyo costo se actualiza.
     * @param costo      nuevo costo de compra recibido en el restock.
     * @return número de filas actualizadas: 1 si el artículo existe, 0 si no.
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Articulo a SET a.costo = :costo WHERE a.articuloId = :articuloId")
    int actualizarCosto(@Param("articuloId") Long articuloId, @Param("costo") Double costo);

    /**
     * Obtiene todos los artículos activos registrados en la tabla Articulo
     * para reportes operativos. El nombre está en inglés por ser consulta
     * derivada de Spring Data (regla 4.7.1).
     *
     * @return lista de artículos activos; vacía si no hay ninguno.
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     * Fecha creación: 26-11-2026
     * Fecha modificación: 26-11-2026
     */
    List<Articulo> findByActivoTrue();

    /**
     * Obtiene los artículos activos ordenados por existencias de mayor a menor
     * para el reporte de existencias del inventario (INV-13). El nombre está
     * en inglés por ser consulta derivada de Spring Data (regla 4.7.1).
     *
     * @return lista de artículos activos ordenados descendentemente por existencias.
     * @author Islas López Isis Jezabel Equipo 1
     * @author González Saucedo Oscar Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     * Fecha creación: 23-11-2026
     * Fecha modificación: 26-11-2026
     */
    List<Articulo> findByActivoTrueOrderByExistenciasDesc();

    /**
     * Lista los artículos activos cuyo nivel de existencias es menor o igual a
     * sus existencias mínimas, ordenados de menor a mayor para el reporte de
     * bajo stock (INV-13).
     *
     * @return lista de artículos activos con bajo stock ordenados de manera
     *         ascendente por existencias.
     * @author Islas López Isis Jezabel Equipo 1
     * @author González Saucedo Oscar Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     * Fecha creación: 23-11-2026
     * Fecha modificación: 26-11-2026
     */
    @Query("SELECT a FROM Articulo a WHERE a.activo = true AND a.existencias <= a.existenciasMinimas ORDER BY a.existencias ASC")
    List<Articulo> listarArticulosBajoStock();

    /**
     * Calcula el costo total del inventario activo sumando el valor de cada
     * artículo (costo por existencias) y devolviendo cero si no hay registros
     * (INV-13).
     *
     * @return valor monetario total acumulado del inventario activo.
     * @author Islas López Isis Jezabel Equipo 1
     * @author González Saucedo Oscar Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     * Fecha creación: 23-11-2026
     * Fecha modificación: 26-11-2026
     */
    @Query("SELECT COALESCE(SUM(a.costo * a.existencias), 0.0) FROM Articulo a WHERE a.activo = true")
    Double calcularCostoTotalInventario();

    /**
     * Artículos activos sin ningún ajuste de salida (DECREMENTO) desde la
     * fecha indicada. Lo usa el reporte de baja salida (INV-13).
     *
     * @param desde primera fecha que cuenta como salida reciente.
     * @param tipo  tipo de ajuste que representa una salida.
     * @return artículos sin salidas en el periodo.
     * @author González de Santiago Zurisadai Equipo 1
     */
    @Query("SELECT a FROM Articulo a WHERE a.activo = true AND NOT EXISTS ("
            + "SELECT j.ajusteId FROM AjusteInventario j WHERE j.articulo = a "
            + "AND j.tipo = :tipo AND j.fechaAjuste >= :desde) ORDER BY a.nombre")
    List<Articulo> listarArticulosSinSalidaDesde(@Param("desde") LocalDate desde, @Param("tipo") TipoAjuste tipo);

    /**
     * Búsqueda de artículos activos con filtros opcionales (INV-12). Los
     * textos se comparan sin distinguir mayúsculas y por coincidencia parcial;
     * un texto vacío no filtra. Si limiteCaducidad es nulo no se filtra por
     * caducidad; si trae fecha, solo regresa perecederos que caducan a más
     * tardar ese día.
     *
     * @param articuloId      identificador exacto o null.
     * @param nombre          parte del nombre ("" para no filtrar).
     * @param proveedor       parte del proveedor ("" para no filtrar).
     * @param marca           parte de la marca ("" para no filtrar).
     * @param limiteCaducidad fecha límite de caducidad o null.
     * @return artículos que cumplen todos los filtros, ordenados por nombre.
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 10-12-2026
     * Fecha modificación: 10-12-2026
     */
    @Query("SELECT a FROM Articulo a WHERE a.activo = true "
            + "AND (:articuloId IS NULL OR a.articuloId = :articuloId) "
            + "AND LOWER(a.nombre) LIKE LOWER(CONCAT('%', :nombre, '%')) "
            + "AND LOWER(a.proveedor) LIKE LOWER(CONCAT('%', :proveedor, '%')) "
            + "AND LOWER(a.marca) LIKE LOWER(CONCAT('%', :marca, '%')) "
            + "AND (CAST(:limiteCaducidad AS LocalDate) IS NULL OR (a.fechaCaducidad IS NOT NULL "
            + "AND a.fechaCaducidad <= :limiteCaducidad)) "
            + "ORDER BY a.nombre")
    List<Articulo> consultarArticulos(@Param("articuloId") Long articuloId,
                                      @Param("nombre") String nombre,
                                      @Param("proveedor") String proveedor,
                                      @Param("marca") String marca,
                                      @Param("limiteCaducidad") LocalDate limiteCaducidad);
}
