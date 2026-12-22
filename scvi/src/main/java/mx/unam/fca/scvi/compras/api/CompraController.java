package mx.unam.fca.scvi.compras.api;

import java.time.LocalDate;
import mx.unam.fca.scvi.compras.dominio.EstadoCompra;
import mx.unam.fca.scvi.compras.aplicacion.CompraService;
import mx.unam.fca.scvi.compras.aplicacion.DevolucionCompraService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * API REST de compras y devoluciones sobre compra.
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
@RestController
@RequestMapping("/api/compras")
public class CompraController {

    /** Cuerpo de una cancelación: quién cancela y por qué. */
    public record CancelacionRequest(Long usuarioId, String motivo) {
    }

    private final CompraService compraService;

    private final DevolucionCompraService devolucionService;

    public CompraController(CompraService compraService, DevolucionCompraService devolucionService) {
        this.compraService = compraService;
        this.devolucionService = devolucionService;
    }

    /** COM-21 a COM-24: consulta única con filtros. */
    @GetMapping
    public CompraService.Consulta consultar(@RequestParam("desde")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam("hasta") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(name = "proveedorId", required = false) Long proveedorId,
            @RequestParam(name = "proveedor", required = false) String proveedor,
            @RequestParam(name = "articuloId", required = false) Long articuloId,
            @RequestParam(name = "estado", required = false) EstadoCompra estado) {
        return compraService.consultar(desde, hasta, proveedorId, proveedor, articuloId, estado);
    }

    /** COM-18. */
    @GetMapping("/{id}")
    public CompraService.Resultado obtener(@PathVariable("id") long id) {
        return compraService.obtener(id);
    }

    /** COM-17: total antes de confirmar. */
    @GetMapping("/ordenes/{ordenCompraId}/vista-previa")
    public CompraService.VistaPrevia vistaPrevia(@PathVariable("ordenCompraId") long ordenCompraId) {
        return compraService.vistaPrevia(ordenCompraId);
    }

    /** COM-17. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CompraService.Resultado registrar(@RequestBody CompraService.Solicitud solicitud) {
        return compraService.registrar(solicitud);
    }

    /** COM-19. */
    @PostMapping("/{id}/cancelar")
    public CompraService.Cancelacion cancelar(@PathVariable("id") long id, @RequestBody CancelacionRequest request) {
        return compraService.cancelar(id, request.usuarioId(), request.motivo());
    }

    /** COM-20: total antes de confirmar. */
    @PostMapping("/{id}/devoluciones/vista-previa")
    public DevolucionCompraService.Resultado vistaPreviaDevolucion(@PathVariable("id") long id,
            @RequestBody DevolucionCompraService.Solicitud solicitud) {
        return devolucionService.vistaPrevia(id, solicitud);
    }

    /** COM-20. */
    @PostMapping("/{id}/devoluciones")
    @ResponseStatus(HttpStatus.CREATED)
    public DevolucionCompraService.Resultado devolver(@PathVariable("id") long id,
            @RequestBody DevolucionCompraService.Solicitud solicitud) {
        return devolucionService.registrar(id, solicitud);
    }
}
