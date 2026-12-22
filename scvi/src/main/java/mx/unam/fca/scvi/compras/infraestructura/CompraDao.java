package mx.unam.fca.scvi.compras.infraestructura;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import mx.unam.fca.scvi.compras.dominio.Compra;
import mx.unam.fca.scvi.compras.dominio.DetalleCompra;
import mx.unam.fca.scvi.compras.dominio.EstadoCompra;
import org.springframework.stereotype.Repository;

/**
 * Acceso a datos de las tablas Compra y DetalleCompra.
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
public class CompraDao {

    @PersistenceContext
    private EntityManager em;

    /** Guarda una compra. */
    public Compra insertarCompra(Compra compra) {
        em.persist(compra);
        em.flush();
        return compra;
    }

    /** Guarda una línea. */
    public void insertarDetalle(DetalleCompra detalle) {
        em.persist(detalle);
        em.flush();
    }

    /** Compra por identificador. */
    public Optional<Compra> getCompra(long compraId) {
        return Optional.ofNullable(em.find(Compra.class, compraId));
    }

    /** Bloquea la compra para que dos devoluciones o cancelaciones no se procesen a la vez. */
    public Optional<Compra> getCompraParaActualizar(long compraId) {
        Compra compra = em.find(Compra.class, compraId);
        if (compra != null) {
            em.refresh(compra, LockModeType.PESSIMISTIC_WRITE);
        }
        return Optional.ofNullable(compra);
    }

    /** Compra de un proveedor con ese número de factura. */
    public Optional<Compra> buscarPorFactura(long proveedorId, String numeroFactura) {
        return em.createQuery("SELECT c FROM Compra c WHERE c.proveedorId = :proveedor "
                        + "AND c.numeroFactura = :factura", Compra.class)
                .setParameter("proveedor", proveedorId)
                .setParameter("factura", numeroFactura)
                .setMaxResults(1)
                .getResultStream().findFirst();
    }

    /** Líneas del documento indicado. */
    public List<DetalleCompra> detalles(long compraId) {
        return em.createQuery("SELECT d FROM DetalleCompra d WHERE d.compraId = :compra ORDER BY d.detalleCompraId",
                        DetalleCompra.class)
                .setParameter("compra", compraId)
                .getResultList();
    }

    /** Envía a la base los cambios de las entidades administradas. */
    public void guardarCambios() {
        em.flush();
    }

    /** Consulta única de compras por periodo (fecha de compra), con proveedor, artículo y estado opcionales. */
    public List<Compra> buscar(LocalDate desde, LocalDate hasta, Long proveedorId, Long articuloId,
                               EstadoCompra estado) {
        boolean porCancelacion = estado == EstadoCompra.CANCELADA;
        StringBuilder jpql = new StringBuilder("SELECT c FROM Compra c WHERE ");
        jpql.append(porCancelacion ? "c.fechaCancelacion >= :inicio AND c.fechaCancelacion < :fin"
                : "c.fechaCompra BETWEEN :desde AND :hasta");
        if (proveedorId != null) {
            jpql.append(" AND c.proveedorId = :proveedor");
        }
        if (articuloId != null) {
            jpql.append(" AND EXISTS (SELECT d.detalleCompraId FROM DetalleCompra d "
                    + "WHERE d.compraId = c.compraId AND d.articuloId = :articulo)");
        }
        if (estado != null) {
            jpql.append(" AND c.estado = :estado");
        }
        jpql.append(" ORDER BY c.fechaCompra, c.compraId");
        TypedQuery<Compra> consulta = em.createQuery(jpql.toString(), Compra.class);
        if (porCancelacion) {
            consulta.setParameter("inicio", desde.atStartOfDay())
                    .setParameter("fin", hasta.plusDays(1).atStartOfDay());
        } else {
            consulta.setParameter("desde", desde).setParameter("hasta", hasta);
        }
        if (proveedorId != null) {
            consulta.setParameter("proveedor", proveedorId);
        }
        if (articuloId != null) {
            consulta.setParameter("articulo", articuloId);
        }
        if (estado != null) {
            consulta.setParameter("estado", estado);
        }
        return consulta.getResultList();
    }
}
