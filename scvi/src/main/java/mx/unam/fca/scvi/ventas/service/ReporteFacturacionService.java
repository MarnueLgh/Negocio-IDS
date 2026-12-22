package mx.unam.fca.scvi.ventas.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import mx.unam.fca.scvi.ventas.common.NoEncontradoException;
import mx.unam.fca.scvi.ventas.common.Reglas;
import mx.unam.fca.scvi.ventas.dao.ClienteDao;
import mx.unam.fca.scvi.ventas.dao.PedidoDao;
import mx.unam.fca.scvi.ventas.dao.ReporteFacturacionDao;
import mx.unam.fca.scvi.ventas.dao.VendedorDao;
import mx.unam.fca.scvi.ventas.dao.ZonaDao;
import mx.unam.fca.scvi.ventas.integracion.InventarioGateway;
import mx.unam.fca.scvi.ventas.model.Cliente;
import mx.unam.fca.scvi.ventas.model.Factura;
import mx.unam.fca.scvi.ventas.model.Pedido;
import mx.unam.fca.scvi.ventas.model.ResumenFacturacionVendedor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reportes de pedidos pendientes (9 a 11) y de facturación (13 a 17). Los reportes 12 y 18 a 20 viven en sus servicios.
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
@Service
@Transactional
public class ReporteFacturacionService {

    /**
     * Total facturado a un cliente en un periodo y las facturas que lo componen (V-13).
     *
     * @param clienteId      identificador del cliente.
     * @param cliente        nombre del cliente.
     * @param desde          primer día del periodo.
     * @param hasta          último día del periodo.
     * @param totalFacturado suma del total, con IVA, de las facturas.
     * @param facturas       facturas emitidas, ordenadas por fecha.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    public record FacturacionCliente(Long clienteId, String cliente, LocalDate desde, LocalDate hasta,
                                     BigDecimal totalFacturado, List<Factura> facturas) {
    }

    private final PedidoDao pedidoDao;
    private final ReporteFacturacionDao reporteDao;
    private final ClienteDao clienteDao;
    private final VendedorDao vendedorDao;
    private final InventarioGateway inventario;
    private final ZonaDao zonaDao;

    public ReporteFacturacionService(PedidoDao pedidoDao, ReporteFacturacionDao reporteDao, ClienteDao clienteDao,
                                     VendedorDao vendedorDao, InventarioGateway inventario, ZonaDao zonaDao) {
        this.clienteDao = clienteDao;
        this.vendedorDao = vendedorDao;
        this.inventario = inventario;
        this.zonaDao = zonaDao;
        this.pedidoDao = pedidoDao;
        this.reporteDao = reporteDao;
    }

    public List<Pedido> pedidosPendientes(LocalDate desde, LocalDate hasta) {
        Reglas.periodo(desde, hasta);
        return Reglas.conDatos(pedidoDao.pendientesPorPeriodo(desde, hasta));
    }

    public List<Pedido> pedidosPendientesDeCliente(long clienteId) {
        Reglas.existe(clienteDao.buscarCliente(clienteId));
        return Reglas.conDatos(pedidoDao.pendientesDeCliente(clienteId));
    }

    public List<Pedido> pedidosPendientesDeVendedor(long vendedorId) {
        Reglas.existe(vendedorDao.buscarPorId(vendedorId));
        return Reglas.conDatos(pedidoDao.pendientesDeVendedor(vendedorId));
    }

    public List<Map<String, Object>> facturacionPorCliente(LocalDate desde, LocalDate hasta) {
        Reglas.periodo(desde, hasta);
        return Reglas.conDatos(reporteDao.porCliente(desde, hasta));
    }

    /**
     * Consulta el total facturado a un cliente en un periodo con el detalle de sus facturas (V-13).
     * Incluye facturas de pedidos y de ventas directas, también de clientes dados de baja; omite las canceladas.
     *
     * @param clienteId identificador del cliente.
     * @param desde     primer día del periodo, incluido.
     * @param hasta     último día del periodo, incluido.
     * @return total facturado y facturas que lo componen.
     * @throws mx.unam.fca.scvi.ventas.common.ReglaNegocioException si el periodo es inválido.
     * @throws mx.unam.fca.scvi.ventas.common.NoEncontradoException si el cliente no existe o no tiene
     * facturación en el periodo.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    public FacturacionCliente consultarFacturacionDeCliente(long clienteId, LocalDate desde, LocalDate hasta) {
        Reglas.periodo(desde, hasta);
        Cliente cliente = Reglas.encontrado(clienteDao.buscarCliente(clienteId), Reglas.ID_INEXISTENTE);
        List<Factura> facturas = reporteDao.listarFacturasDeCliente(clienteId, desde, hasta);
        if (facturas.isEmpty()) {
            throw new NoEncontradoException("El cliente " + cliente.getNombre()
                    + " no tiene facturación en el periodo");
        }
        BigDecimal totalFacturado = facturas.stream().map(Factura::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new FacturacionCliente(clienteId, cliente.getNombre(), desde, hasta, totalFacturado, facturas);
    }

    public List<Map<String, Object>> facturacionPorVendedor(LocalDate desde, LocalDate hasta) {
        Reglas.periodo(desde, hasta);
        return Reglas.conDatos(reporteDao.porVendedor(desde, hasta));
    }

    /**
     * Consulta el total facturado por un vendedor en un periodo con el detalle de sus facturas (V-14).
     * Incluye a vendedores dados de baja y omite las facturas canceladas.
     *
     * @param vendedorId identificador del vendedor; un cajero no es válido.
     * @param desde      primer día del periodo, incluido.
     * @param hasta      último día del periodo, incluido.
     * @return total facturado y facturas que lo componen.
     * @throws mx.unam.fca.scvi.ventas.common.ReglaNegocioException si el periodo es inválido.
     * @throws mx.unam.fca.scvi.ventas.common.NoEncontradoException si el vendedor no existe o no tiene
     * facturación en el periodo.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    public ResumenFacturacionVendedor consultarFacturacionDeVendedor(long vendedorId, LocalDate desde,
                                                                     LocalDate hasta) {
        Reglas.periodo(desde, hasta);
        String vendedor = Reglas.encontrado(vendedorDao.buscarPorId(vendedorId), Reglas.ID_INEXISTENTE).getNombre();
        ResumenFacturacionVendedor resumen = ResumenFacturacionVendedor.crear(vendedorId, vendedor, desde, hasta,
                reporteDao.listarFacturasDeVendedor(vendedorId, desde, hasta));
        if (resumen.facturas().isEmpty()) {
            throw new NoEncontradoException("El vendedor " + vendedor + " no tiene facturación en el periodo");
        }
        return resumen;
    }

    /** Reporte 15: por producto; si se indica articuloId, solo ese producto. */
    public List<Map<String, Object>> facturacionPorProducto(LocalDate desde, LocalDate hasta, Long articuloId) {
        Reglas.periodo(desde, hasta);
        List<Map<String, Object>> filas = reporteDao.porProducto(desde, hasta, false);
        if (articuloId == null) {
            return Reglas.conDatos(filas);
        }
        Reglas.existe(inventario.buscarPorId(articuloId));
        return Reglas.conDatos(filas.stream()
                .filter(fila -> articuloId.equals(((Number) fila.get("articuloId")).longValue()))
                .toList());
    }

    /** Reporte 16: artículos de mayor a menor número de unidades facturadas. */
    public List<Map<String, Object>> rankingArticulos(LocalDate desde, LocalDate hasta) {
        Reglas.periodo(desde, hasta);
        return Reglas.conDatos(reporteDao.porProducto(desde, hasta, true));
    }

    public List<Map<String, Object>> facturacionPorZona(LocalDate desde, LocalDate hasta) {
        Reglas.periodo(desde, hasta);
        return Reglas.conDatos(reporteDao.porZona(desde, hasta));
    }

    /**
     * Consulta el total facturado en una zona durante un periodo con el detalle de sus facturas (V-17).
     * La zona es la que el cliente tiene actualmente. Admite zonas inactivas y omite las facturas canceladas.
     *
     * @param zonaId identificador de la zona.
     * @param desde  primer día del periodo, incluido.
     * @param hasta  último día del periodo, incluido.
     * @return total facturado y facturas que lo componen.
     * @throws mx.unam.fca.scvi.ventas.common.ReglaNegocioException si el periodo es inválido.
     * @throws mx.unam.fca.scvi.ventas.common.NoEncontradoException si la zona no existe o no tiene
     * facturación en el periodo.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    public ResumenFacturacionZona consultarFacturacionDeZona(long zonaId, LocalDate desde, LocalDate hasta) {
        Reglas.periodo(desde, hasta);
        String zona = Reglas.encontrado(zonaDao.buscarPorId(zonaId), Reglas.ID_INEXISTENTE).getNombre();
        ResumenFacturacionZona resumen = ResumenFacturacionZona.crear(zonaId, zona, desde, hasta,
                reporteDao.listarFacturasDeZona(zonaId, desde, hasta));
        if (resumen.facturas().isEmpty()) {
            throw new NoEncontradoException("La zona " + zona + " no tiene facturación en el periodo");
        }
        return resumen;
    }
}
