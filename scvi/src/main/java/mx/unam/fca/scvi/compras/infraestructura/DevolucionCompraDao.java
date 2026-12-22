package mx.unam.fca.scvi.compras.infraestructura;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import mx.unam.fca.scvi.compras.dominio.DetalleDevolucionCompra;
import mx.unam.fca.scvi.compras.dominio.DevolucionCompra;
import org.springframework.stereotype.Repository;

/**
 * Acceso a datos de las tablas DevolucionCompra y DetalleDevolucionCompra.
 *
 * Subsistema: Compras.
 *
 * @author Álvarez Aguilar Saúl Antonio Equipo 2
 * @author Pérez Flores Roberto Carlos Equipo 2
 * @author Pérez Muñoz Diego Equipo 2
 *
 * Fecha creación: 29-11-2026
 *
 * Fecha modificación: 15-12-2026
 *
 * Contacto en caso de fallos: Diego_prmz
 */
@Repository
public class DevolucionCompraDao {

    @PersistenceContext
    private EntityManager em;

    /** Guarda una devolución. */
    public DevolucionCompra insertarDevolucion(DevolucionCompra devolucion) {
        em.persist(devolucion);
        em.flush();
        return devolucion;
    }

    /** Guarda una línea. */
    public void insertarDetalle(DetalleDevolucionCompra detalle) {
        em.persist(detalle);
        em.flush();
    }

    /** Registros de una compra. */
    public List<DevolucionCompra> porCompra(long compraId) {
        return em.createQuery("SELECT d FROM DevolucionCompra d WHERE d.compraId = :compra "
                        + "ORDER BY d.devolucionCompraId", DevolucionCompra.class)
                .setParameter("compra", compraId)
                .getResultList();
    }

    /** Líneas de todas las devoluciones de una compra, para no devolver más de lo comprado. */
    public List<DetalleDevolucionCompra> detallesPorCompra(long compraId) {
        return em.createQuery("SELECT d FROM DetalleDevolucionCompra d, DevolucionCompra v "
                        + "WHERE d.devolucionCompraId = v.devolucionCompraId AND v.compraId = :compra",
                        DetalleDevolucionCompra.class)
                .setParameter("compra", compraId)
                .getResultList();
    }
}
