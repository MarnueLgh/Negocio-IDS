package mx.unam.fca.scvi.ventas.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import java.math.BigDecimal;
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
 * Fecha modificación: 21-12-2026
 *
 * Contacto en caso de fallos: Diego_prmz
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

    /**
     * Obtiene un pedido y bloquea su fila hasta el fin de la transacción, para que una modificación, una entrega
     * y una cancelación simultáneas del mismo pedido se ejecuten una después de otra.
     *
     * @param pedidoId identificador del pedido.
     * @return pedido bloqueado, o vacío si no existe.
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    public Optional<Pedido> obtenerPedidoConBloqueo(long pedidoId) {
        return Optional.ofNullable(em.find(Pedido.class, pedidoId, LockModeType.PESSIMISTIC_WRITE));
    }

    /**
     * Guarda en la tabla DetallePedido los cambios de una línea existente.
     *
     * @param detalle línea con su identificador y sus nuevos valores.
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    public void actualizarDetalle(DetallePedido detalle) {
        em.merge(detalle);
        em.flush();
    }

    /**
     * Elimina físicamente una línea de la tabla DetallePedido. Solo debe usarse con líneas de pedidos pendientes
     * cuyas entregas, si existen, se conservan en otra línea: así no se pierde historial de ventas.
     *
     * @param detallePedidoId identificador de la línea; si no existe, no se hace ningún cambio.
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    public void eliminarDetalle(long detallePedidoId) {
        DetallePedido detalle = em.find(DetallePedido.class, detallePedidoId);
        if (detalle != null) {
            em.remove(detalle);
            em.flush();
        }
    }

    /**
     * Actualiza los importes de un pedido en la tabla Pedido.
     *
     * @param pedidoId identificador del pedido; si no existe, no se hace ningún cambio.
     * @param subtotal suma de los importes de las líneas.
     * @param iva      impuesto del subtotal.
     * @param total    subtotal más impuesto.
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    public void actualizarImportes(long pedidoId, BigDecimal subtotal, BigDecimal iva, BigDecimal total) {
        Pedido pedido = em.find(Pedido.class, pedidoId);
        if (pedido != null) {
            pedido.setSubtotal(subtotal);
            pedido.setIva(iva);
            pedido.setTotal(total);
            em.flush();
        }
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
