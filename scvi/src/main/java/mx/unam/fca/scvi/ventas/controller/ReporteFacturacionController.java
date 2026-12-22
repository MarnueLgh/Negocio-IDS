package mx.unam.fca.scvi.ventas.controller;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import mx.unam.fca.scvi.ventas.model.CuentaPorCobrar;
import mx.unam.fca.scvi.ventas.model.Factura;
import mx.unam.fca.scvi.ventas.model.Pedido;
import mx.unam.fca.scvi.ventas.model.ResumenFacturacionVendedor;
import mx.unam.fca.scvi.ventas.service.CuentaPorCobrarService;
import mx.unam.fca.scvi.ventas.service.FacturacionService;
import mx.unam.fca.scvi.ventas.service.ReporteFacturacionService;
import mx.unam.fca.scvi.ventas.service.ResumenFacturacionZona;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Reportes 9 a 20 del subsistema de ventas (fechas en formato AAAA-MM-DD).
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
@RestController
@RequestMapping("/api/reportes")
public class ReporteFacturacionController {

    private final ReporteFacturacionService reporteService;
    private final FacturacionService facturacionService;
    private final CuentaPorCobrarService cuentaService;

    public ReporteFacturacionController(ReporteFacturacionService reporteService,
                                        FacturacionService facturacionService,
                                        CuentaPorCobrarService cuentaService) {
        this.reporteService = reporteService;
        this.facturacionService = facturacionService;
        this.cuentaService = cuentaService;
    }

    @GetMapping("/pedidos/pendientes")
    public List<Pedido> pedidosPendientes(
            @RequestParam("desde") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam("hasta") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return reporteService.pedidosPendientes(desde, hasta);
    }

    @GetMapping("/pedidos/pendientes/cliente/{id}")
    public List<Pedido> pedidosPendientesDeCliente(@PathVariable("id") long id) {
        return reporteService.pedidosPendientesDeCliente(id);
    }

    @GetMapping("/pedidos/pendientes/vendedor/{id}")
    public List<Pedido> pedidosPendientesDeVendedor(@PathVariable("id") long id) {
        return reporteService.pedidosPendientesDeVendedor(id);
    }

    @GetMapping("/facturacion/periodo")
    public List<Factura> facturas(
            @RequestParam("desde") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam("hasta") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return facturacionService.listar(desde, hasta);
    }

    @GetMapping("/facturacion/clientes")
    public List<Map<String, Object>> porCliente(
            @RequestParam("desde") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam("hasta") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return reporteService.facturacionPorCliente(desde, hasta);
    }

    /**
     * Consulta el total facturado a un cliente en un periodo y sus facturas (V-13).
     *
     * @param id    identificador del cliente.
     * @param desde primer día del periodo, incluido.
     * @param hasta último día del periodo, incluido.
     * @return total facturado y facturas que lo componen (HTTP 200).
     * @throws mx.unam.fca.scvi.ventas.common.ReglaNegocioException si el periodo es inválido (HTTP 422).
     * @throws mx.unam.fca.scvi.ventas.common.NoEncontradoException si el cliente no existe o no tiene
     * facturación en el periodo (HTTP 404).
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @GetMapping("/facturacion/clientes/{id}")
    public ReporteFacturacionService.FacturacionCliente facturacionDeCliente(
            @PathVariable("id") long id,
            @RequestParam("desde") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam("hasta") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return reporteService.consultarFacturacionDeCliente(id, desde, hasta);
    }

    @GetMapping("/facturacion/vendedores")
    public List<Map<String, Object>> porVendedor(
            @RequestParam("desde") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam("hasta") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return reporteService.facturacionPorVendedor(desde, hasta);
    }

    /**
     * Consulta el total facturado por un vendedor en un periodo y sus facturas (V-14).
     *
     * @param id    identificador del vendedor.
     * @param desde primer día del periodo, incluido.
     * @param hasta último día del periodo, incluido.
     * @return total facturado y facturas que lo componen (HTTP 200).
     * @throws mx.unam.fca.scvi.ventas.common.ReglaNegocioException si el periodo es inválido (HTTP 422).
     * @throws mx.unam.fca.scvi.ventas.common.NoEncontradoException si el vendedor no existe o no tiene
     * facturación en el periodo (HTTP 404).
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @GetMapping("/facturacion/vendedores/{id}")
    public ResumenFacturacionVendedor facturacionDeVendedor(
            @PathVariable("id") long id,
            @RequestParam("desde") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam("hasta") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return reporteService.consultarFacturacionDeVendedor(id, desde, hasta);
    }

    @GetMapping("/facturacion/productos")
    public List<Map<String, Object>> porProducto(
            @RequestParam("desde") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam("hasta") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(name = "articuloId", required = false) Long articuloId) {
        return reporteService.facturacionPorProducto(desde, hasta, articuloId);
    }

    @GetMapping("/facturacion/ranking-articulos")
    public List<Map<String, Object>> ranking(
            @RequestParam("desde") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam("hasta") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return reporteService.rankingArticulos(desde, hasta);
    }

    @GetMapping("/facturacion/zonas")
    public List<Map<String, Object>> porZona(
            @RequestParam("desde") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam("hasta") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return reporteService.facturacionPorZona(desde, hasta);
    }

    /**
     * Consulta el total facturado en una zona durante un periodo y sus facturas (V-17).
     *
     * @param id    identificador de la zona.
     * @param desde primer día del periodo, incluido.
     * @param hasta último día del periodo, incluido.
     * @return total facturado y facturas que lo componen (HTTP 200).
     * @throws mx.unam.fca.scvi.ventas.common.ReglaNegocioException si el periodo es inválido (HTTP 422).
     * @throws mx.unam.fca.scvi.ventas.common.NoEncontradoException si la zona no existe o no tiene
     * facturación en el periodo (HTTP 404).
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @GetMapping("/facturacion/zonas/{id}")
    public ResumenFacturacionZona facturacionDeZona(
            @PathVariable("id") long id,
            @RequestParam("desde") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam("hasta") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return reporteService.consultarFacturacionDeZona(id, desde, hasta);
    }

    @GetMapping("/cxc/cliente/{id}")
    public List<CuentaPorCobrar> cxcDeCliente(@PathVariable("id") long id) {
        return cuentaService.porCliente(id);
    }

    /**
     * Consulta las cuentas por cobrar con saldo generadas en un periodo y su total (V-19).
     *
     * @param desde primer día del periodo, incluido.
     * @param hasta último día del periodo, incluido.
     * @return total pendiente y cuentas del periodo (HTTP 200).
     * @throws mx.unam.fca.scvi.ventas.common.ReglaNegocioException si el periodo es inválido (HTTP 422).
     * @throws mx.unam.fca.scvi.ventas.common.NoEncontradoException si no hay cuentas con saldo (HTTP 404).
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @GetMapping("/cxc/periodo")
    public CuentaPorCobrarService.CuentasPeriodo cxcPorPeriodo(
            @RequestParam("desde") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam("hasta") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return cuentaService.porPeriodo(desde, hasta);
    }

    @GetMapping("/cxc/vencidas")
    public List<CuentaPorCobrarService.CuentaVencida> cxcVencidas() {
        return cuentaService.vencidas();
    }
}
