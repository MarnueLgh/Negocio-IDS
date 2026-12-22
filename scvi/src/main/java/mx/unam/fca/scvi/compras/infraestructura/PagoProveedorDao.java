package mx.unam.fca.scvi.compras.infraestructura;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import mx.unam.fca.scvi.compras.dominio.DetallePagoProveedor;
import mx.unam.fca.scvi.compras.dominio.PagoProveedor;
import org.springframework.stereotype.Repository;

/**
 * Acceso a datos de las tablas PagoProveedor y DetallePagoProveedor.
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
public class PagoProveedorDao {

    @PersistenceContext
    private EntityManager em;

    /** Guarda un pago. */
    public PagoProveedor insertarPago(PagoProveedor pago) {
        em.persist(pago);
        em.flush();
        return pago;
    }

    /** Guarda una línea. */
    public void insertarDetalle(DetallePagoProveedor detalle) {
        em.persist(detalle);
        em.flush();
    }

    /** Pago por identificador. */
    public Optional<PagoProveedor> getPago(long pagoProveedorId) {
        return Optional.ofNullable(em.find(PagoProveedor.class, pagoProveedorId));
    }

    /** Líneas del documento indicado. */
    public List<DetallePagoProveedor> detalles(long pagoProveedorId) {
        return em.createQuery("SELECT d FROM DetallePagoProveedor d WHERE d.pagoProveedorId = :pago "
                        + "ORDER BY d.detallePagoProveedorId", DetallePagoProveedor.class)
                .setParameter("pago", pagoProveedorId)
                .getResultList();
    }

    /** Pagos hechos a un proveedor en un periodo. */
    public List<PagoProveedor> porProveedorYPeriodo(long proveedorId, LocalDate desde, LocalDate hasta) {
        return em.createQuery("SELECT p FROM PagoProveedor p WHERE p.proveedorId = :proveedor "
                        + "AND p.fechaPago BETWEEN :desde AND :hasta ORDER BY p.fechaPago, p.pagoProveedorId",
                        PagoProveedor.class)
                .setParameter("proveedor", proveedorId)
                .setParameter("desde", desde)
                .setParameter("hasta", hasta)
                .getResultList();
    }
}
