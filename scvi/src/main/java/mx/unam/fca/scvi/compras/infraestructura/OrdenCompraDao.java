package mx.unam.fca.scvi.compras.infraestructura;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import mx.unam.fca.scvi.compras.dominio.DetalleOrdenCompra;
import mx.unam.fca.scvi.compras.dominio.EstadoOrden;
import mx.unam.fca.scvi.compras.dominio.OrdenCompra;
import mx.unam.fca.scvi.compras.dominio.RecepcionOrden;
import org.springframework.stereotype.Repository;

/**
 * Acceso a datos de las tablas OrdenCompra, DetalleOrdenCompra y RecepcionOrden.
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
public class OrdenCompraDao {

    @PersistenceContext
    private EntityManager em;

    /** Guarda una orden de compra. */
    public OrdenCompra insertarOrden(OrdenCompra orden) {
        em.persist(orden);
        em.flush();
        return orden;
    }

    /** Guarda una línea. */
    public void insertarDetalle(DetalleOrdenCompra detalle) {
        em.persist(detalle);
        em.flush();
    }

    /** Elimina las líneas de una orden para volver a capturarlas. */
    public void borrarDetalles(long ordenCompraId) {
        detalles(ordenCompraId).forEach(em::remove);
        em.flush();
    }

    /** Orden por identificador. */
    public Optional<OrdenCompra> getOrden(long ordenCompraId) {
        return Optional.ofNullable(em.find(OrdenCompra.class, ordenCompraId));
    }

    /** Líneas del documento indicado. */
    public List<DetalleOrdenCompra> detalles(long ordenCompraId) {
        return em.createQuery("SELECT d FROM DetalleOrdenCompra d WHERE d.ordenCompraId = :orden "
                        + "ORDER BY d.detalleOrdenCompraId", DetalleOrdenCompra.class)
                .setParameter("orden", ordenCompraId)
                .getResultList();
    }

    /** Envía a la base los cambios de las entidades administradas. */
    public void guardarCambios() {
        em.flush();
    }

    /** Consulta única de órdenes: cada filtro es opcional (null = sin filtrar). */
    public List<OrdenCompra> buscar(Long proveedorId, Long articuloId, EstadoOrden estado, LocalDate desde,
                                    LocalDate hasta) {
        StringBuilder jpql = new StringBuilder("SELECT o FROM OrdenCompra o WHERE 1 = 1");
        if (proveedorId != null) {
            jpql.append(" AND o.proveedorId = :proveedor");
        }
        if (articuloId != null) {
            jpql.append(" AND EXISTS (SELECT d.detalleOrdenCompraId FROM DetalleOrdenCompra d "
                    + "WHERE d.ordenCompraId = o.ordenCompraId AND d.articuloId = :articulo)");
        }
        if (estado != null) {
            jpql.append(" AND o.estado = :estado");
        }
        boolean porCancelacion = estado == EstadoOrden.CANCELADA;
        if (desde != null) {
            jpql.append(porCancelacion ? " AND o.fechaCancelacion >= :inicio AND o.fechaCancelacion < :fin"
                    : " AND o.fechaOrden BETWEEN :desde AND :hasta");
        }
        jpql.append(" ORDER BY o.fechaOrden, o.ordenCompraId");
        TypedQuery<OrdenCompra> consulta = em.createQuery(jpql.toString(), OrdenCompra.class);
        if (proveedorId != null) {
            consulta.setParameter("proveedor", proveedorId);
        }
        if (articuloId != null) {
            consulta.setParameter("articulo", articuloId);
        }
        if (estado != null) {
            consulta.setParameter("estado", estado);
        }
        if (desde != null && porCancelacion) {
            consulta.setParameter("inicio", desde.atStartOfDay())
                    .setParameter("fin", hasta.plusDays(1).atStartOfDay());
        } else if (desde != null) {
            consulta.setParameter("desde", desde).setParameter("hasta", hasta);
        }
        return consulta.getResultList();
    }

    /** Liga una recepción con una orden. */
    public void insertarRecepcion(RecepcionOrden recepcion) {
        em.persist(recepcion);
        em.flush();
    }

    /** Recepciones ligadas a una orden. */
    public List<RecepcionOrden> recepciones(long ordenCompraId) {
        return em.createQuery("SELECT r FROM RecepcionOrden r WHERE r.ordenCompraId = :orden ORDER BY r.recepcionId",
                        RecepcionOrden.class)
                .setParameter("orden", ordenCompraId)
                .getResultList();
    }

    /** Busca una recepción. */
    public Optional<RecepcionOrden> buscarRecepcion(long recepcionId) {
        return em.createQuery("SELECT r FROM RecepcionOrden r WHERE r.recepcionId = :recepcion", RecepcionOrden.class)
                .setParameter("recepcion", recepcionId)
                .setMaxResults(1)
                .getResultStream().findFirst();
    }
}
