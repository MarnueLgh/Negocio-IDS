package mx.unam.fca.scvi.ventas.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import mx.unam.fca.scvi.ventas.common.Consultas;
import mx.unam.fca.scvi.ventas.model.EstadoFactura;
import mx.unam.fca.scvi.ventas.model.Factura;
import org.springframework.stereotype.Repository;

/**
 * Consultas de facturación (reportes 13 a 17). Solo facturas EMITIDAS.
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
public class ReporteFacturacionDao {

    @PersistenceContext
    private EntityManager em;

    /** 13. Facturación por cliente en el periodo. */
    public List<Map<String, Object>> porCliente(LocalDate desde, LocalDate hasta) {
        return Consultas.filas(em, "SELECT c.clienteId AS `clienteId`, c.nombre AS `cliente`, "
                + "COUNT(f.facturaId) AS `facturas`, SUM(f.total) AS `total` "
                + "FROM Factura f JOIN Cliente c ON c.clienteId = f.clienteId "
                + "WHERE f.estado = 'EMITIDA' AND f.fechaFactura BETWEEN ? AND ? "
                + "GROUP BY c.clienteId, c.nombre ORDER BY `total` DESC", desde, hasta);
    }

    /**
     * Lista las facturas emitidas a un cliente en el periodo (V-13, tabla Factura); omite las canceladas.
     *
     * @param clienteId identificador del cliente.
     * @param desde     primer día del periodo, incluido.
     * @param hasta     último día del periodo, incluido.
     * @return facturas ordenadas por fecha; lista vacía si no hay ninguna.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    public List<Factura> listarFacturasDeCliente(long clienteId, LocalDate desde, LocalDate hasta) {
        return em.createQuery("SELECT f FROM Factura f WHERE f.clienteId = :cliente AND f.estado = :estado "
                        + "AND f.fechaFactura BETWEEN :desde AND :hasta ORDER BY f.fechaFactura, f.facturaId",
                        Factura.class)
                .setParameter("cliente", clienteId)
                .setParameter("estado", EstadoFactura.EMITIDA)
                .setParameter("desde", desde)
                .setParameter("hasta", hasta)
                .getResultList();
    }

    /** 14. Facturación por vendedor (o cajero, en ventas directas) en el periodo. */
    public List<Map<String, Object>> porVendedor(LocalDate desde, LocalDate hasta) {
        return Consultas.filas(em, "SELECT e.empleadoId AS `vendedorId`, e.nombre AS `vendedor`, "
                + "COUNT(f.facturaId) AS `facturas`, SUM(f.total) AS `total` "
                + "FROM Factura f JOIN Empleado e ON e.empleadoId = f.vendedorId "
                + "WHERE f.estado = 'EMITIDA' AND f.fechaFactura BETWEEN ? AND ? "
                + "GROUP BY e.empleadoId, e.nombre ORDER BY `total` DESC", desde, hasta);
    }

    /**
     * Lista las facturas emitidas por un vendedor en el periodo (V-14, tabla Factura); omite las canceladas.
     *
     * @param vendedorId identificador del vendedor.
     * @param desde      primer día del periodo, incluido.
     * @param hasta      último día del periodo, incluido.
     * @return facturas ordenadas por fecha; lista vacía si no hay ninguna.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    public List<Factura> listarFacturasDeVendedor(long vendedorId, LocalDate desde, LocalDate hasta) {
        return em.createQuery("SELECT f FROM Factura f WHERE f.vendedorId = :vendedor AND f.estado = :estado "
                        + "AND f.fechaFactura BETWEEN :desde AND :hasta ORDER BY f.fechaFactura, f.facturaId",
                        Factura.class)
                .setParameter("vendedor", vendedorId)
                .setParameter("estado", EstadoFactura.EMITIDA)
                .setParameter("desde", desde)
                .setParameter("hasta", hasta)
                .getResultList();
    }

    /** 15 y 16. Facturación por producto; opcionalmente ordenada por unidades vendidas (mayor a menor). */
    public List<Map<String, Object>> porProducto(LocalDate desde, LocalDate hasta, boolean ordenarPorUnidades) {
        String orden = ordenarPorUnidades ? "`unidades` DESC, `importe` DESC" : "`importe` DESC";
        return Consultas.filas(em, "SELECT d.articuloId AS `articuloId`, d.codigo AS `codigo`, "
                + "d.descripcion AS `descripcion`, SUM(d.cantidad) AS `unidades`, SUM(d.importe) AS `importe` "
                + "FROM FacturaDetalle d JOIN Factura f ON f.facturaId = d.facturaId "
                + "WHERE f.estado = 'EMITIDA' AND f.fechaFactura BETWEEN ? AND ? "
                + "GROUP BY d.articuloId, d.codigo, d.descripcion ORDER BY " + orden, desde, hasta);
    }

    /** 17. Facturación por zona (la zona del cliente) en el periodo. */
    public List<Map<String, Object>> porZona(LocalDate desde, LocalDate hasta) {
        return Consultas.filas(em, "SELECT z.zonaId AS `zonaId`, z.nombre AS `zona`, "
                + "COUNT(f.facturaId) AS `facturas`, SUM(f.total) AS `total` "
                + "FROM Factura f JOIN Cliente c ON c.clienteId = f.clienteId "
                + "JOIN Zona z ON z.zonaId = c.zonaId "
                + "WHERE f.estado = 'EMITIDA' AND f.fechaFactura BETWEEN ? AND ? "
                + "GROUP BY z.zonaId, z.nombre ORDER BY `total` DESC", desde, hasta);
    }

    /**
     * Lista las facturas emitidas a los clientes de una zona en el periodo (V-17, tablas Factura y Cliente).
     * Usa la zona actual del cliente, igual que porZona, y omite las facturas canceladas.
     *
     * @param zonaId identificador de la zona.
     * @param desde  primer día del periodo, incluido.
     * @param hasta  último día del periodo, incluido.
     * @return facturas ordenadas por fecha; lista vacía si no hay ninguna.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    public List<Factura> listarFacturasDeZona(long zonaId, LocalDate desde, LocalDate hasta) {
        return em.createQuery("SELECT f FROM Factura f WHERE f.clienteId IN "
                        + "(SELECT c.clienteId FROM Cliente c WHERE c.zonaId = :zona) AND f.estado = :estado "
                        + "AND f.fechaFactura BETWEEN :desde AND :hasta ORDER BY f.fechaFactura, f.facturaId",
                        Factura.class)
                .setParameter("zona", zonaId)
                .setParameter("estado", EstadoFactura.EMITIDA)
                .setParameter("desde", desde)
                .setParameter("hasta", hasta)
                .getResultList();
    }
}
