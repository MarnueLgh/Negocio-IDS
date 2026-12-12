package mx.unam.fca.scvi.ventas.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import mx.unam.fca.scvi.ventas.model.DetallePedido;
import mx.unam.fca.scvi.ventas.model.EstadoPedido;
import mx.unam.fca.scvi.ventas.model.Pedido;
import mx.unam.fca.scvi.ventas.model.ResumenPedido;
import mx.unam.fca.scvi.ventas.model.SentidoOrden;
import org.springframework.stereotype.Repository;

/**
 * Acceso a datos de las tablas Pedido y DetallePedido, incluidas las consultas de los reportes 9 a 11.
 * Un pedido sigue pendiente mientras no se factura.
 *
 * Subsistema: Ventas.
 *
 * @author Álvarez Aguilar Saúl Antonio Equipo 2
 * @author Pérez Flores Roberto Carlos Equipo 2
 * @author Pérez Muñoz Diego Equipo 2
 * @author González Cruz Daniel Equipo 3
 *
 * Fecha creación: 15-11-2026
 *
 * Fecha modificación: 08-12-2026
 */
@Repository
public class PedidoDao {
    /** Un pedido sigue pendiente mientras no se factura: por surtir (PENDIENTE) o entregado sin facturar (ENTREGADO). */
    private static final List<EstadoPedido> NO_FACTURADOS = List.of(EstadoPedido.PENDIENTE, EstadoPedido.ENTREGADO);

    @PersistenceContext
    private EntityManager em;

    public Pedido insertarPedido(Pedido p) {
        em.persist(p);
        em.flush();
        return p;
    }

    public void insertarDetalle(DetallePedido d) {
        em.persist(d);
        em.flush();
    }

    public Optional<Pedido> getPedido(long pedidoId) {
        return Optional.ofNullable(em.find(Pedido.class, pedidoId));
    }

    public List<DetallePedido> detalles(long pedidoId) {
        return em.createQuery("SELECT d FROM DetallePedido d WHERE d.pedidoId = :pedido ORDER BY d.detallePedidoId",
                        DetallePedido.class)
                .setParameter("pedido", pedidoId)
                .getResultList();
    }

    public int actualizarEstado(long pedidoId, EstadoPedido estado) {
        Pedido pedido = em.find(Pedido.class, pedidoId);
        if (pedido == null) {
            return 0;
        }
        pedido.setEstado(estado);
        em.flush();
        return 1;
    }

    public int actualizarPendiente(long detalleId, int cantidadPendiente) {
        DetallePedido detalle = em.find(DetallePedido.class, detalleId);
        if (detalle == null) {
            return 0;
        }
        detalle.setCantidadPendiente(cantidadPendiente);
        em.flush();
        return 1;
    }

    /**
     * Lista todos los pedidos, sin importar su estado, con el nombre de su cliente (tablas Pedido y Cliente).
     * Los pedidos de la misma fecha se ordenan por identificador, en el mismo sentido.
     *
     * @param sentido sentido del orden por fecha del pedido.
     * @return resumen de cada pedido; lista vacía si no hay ninguno.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    public List<ResumenPedido> listar(SentidoOrden sentido) {
        String orden = sentido == SentidoOrden.ASCENDENTE
                ? "p.fechaPedido ASC, p.pedidoId ASC" : "p.fechaPedido DESC, p.pedidoId DESC";
        return em.createQuery("SELECT new mx.unam.fca.scvi.ventas.model.ResumenPedido(p.pedidoId, c.clienteId, "
                        + "c.nombre, p.fechaPedido, p.total, p.estado) "
                        + "FROM Pedido p JOIN Cliente c ON c.clienteId = p.clienteId ORDER BY " + orden,
                        ResumenPedido.class)
                .getResultList();
    }

    /** Reporte 9: pedidos pendientes en un periodo (por fecha del pedido). */
    public List<Pedido> pendientesPorPeriodo(LocalDate desde, LocalDate hasta) {
        return em.createQuery("SELECT p FROM Pedido p WHERE p.estado IN :estados AND p.fechaPedido BETWEEN :desde "
                        + "AND :hasta ORDER BY p.fechaEntrega, p.pedidoId", Pedido.class)
                .setParameter("estados", NO_FACTURADOS)
                .setParameter("desde", desde)
                .setParameter("hasta", hasta)
                .getResultList();
    }

    /** Reporte 10: pedidos pendientes de un cliente. */
    public List<Pedido> pendientesDeCliente(long clienteId) {
        return em.createQuery("SELECT p FROM Pedido p WHERE p.estado IN :estados AND p.clienteId = :cliente "
                        + "ORDER BY p.fechaEntrega, p.pedidoId", Pedido.class)
                .setParameter("estados", NO_FACTURADOS)
                .setParameter("cliente", clienteId)
                .getResultList();
    }

    /** Reporte 11: pedidos pendientes de un vendedor. */
    public List<Pedido> pendientesDeVendedor(long vendedorId) {
        return em.createQuery("SELECT p FROM Pedido p WHERE p.estado IN :estados AND p.vendedorId = :vendedor "
                        + "ORDER BY p.fechaEntrega, p.pedidoId", Pedido.class)
                .setParameter("estados", NO_FACTURADOS)
                .setParameter("vendedor", vendedorId)
                .getResultList();
    }
}
