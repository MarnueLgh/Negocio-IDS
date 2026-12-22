package mx.unam.fca.scvi.compras.api;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import mx.unam.fca.scvi.compras.dominio.EstadoOrden;
import mx.unam.fca.scvi.compras.dominio.OrdenCompra;
import mx.unam.fca.scvi.compras.aplicacion.OrdenCompraService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * API REST de órdenes de compra.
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
@RequestMapping("/api/ordenes-compra")
public class OrdenCompraController {

    /** Cuerpo de una cancelación: quién cancela y por qué. */
    public record CancelacionRequest(Long usuarioId, String motivo) {
    }

    /** Cuerpo para ligar recepciones de Inventario a una orden. */
    public record RecepcionesRequest(List<Long> recepcionIds) {
    }

    private final OrdenCompraService ordenCompraService;

    public OrdenCompraController(OrdenCompraService ordenCompraService) {
        this.ordenCompraService = ordenCompraService;
    }

    /** COM-13 a COM-16: consulta única con filtros. */
    @GetMapping
    public OrdenCompraService.Consulta consultar(@RequestParam(name = "proveedorId", required = false) Long proveedorId,
            @RequestParam(name = "articuloId", required = false) Long articuloId,
            @RequestParam(name = "estado", required = false) EstadoOrden estado,
            @RequestParam(name = "desde", required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(name = "hasta", required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return ordenCompraService.consultar(proveedorId, articuloId, estado, desde, hasta);
    }

    /** COM-12. */
    @GetMapping("/{id}")
    public OrdenCompraService.Resultado obtener(@PathVariable("id") long id) {
        return ordenCompraService.obtener(id);
    }

    /** COM-08: total antes de confirmar. */
    @PostMapping("/vista-previa")
    public OrdenCompraService.Resultado vistaPrevia(@RequestBody OrdenCompraService.Solicitud solicitud) {
        return ordenCompraService.vistaPrevia(solicitud);
    }

    /** COM-08. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrdenCompraService.Resultado crear(@RequestBody OrdenCompraService.Solicitud solicitud) {
        return ordenCompraService.crear(solicitud);
    }

    /** COM-10: total recalculado antes de confirmar. */
    @PostMapping("/{id}/vista-previa")
    public BigDecimal totalModificacion(@PathVariable("id") long id,
                                        @RequestBody OrdenCompraService.Solicitud solicitud) {
        return ordenCompraService.totalModificacion(id, solicitud);
    }

    /** COM-10. */
    @PutMapping("/{id}")
    public OrdenCompraService.Resultado modificar(@PathVariable("id") long id,
                                                  @RequestBody OrdenCompraService.Solicitud solicitud) {
        return ordenCompraService.modificar(id, solicitud);
    }

    /** COM-11. */
    @PostMapping("/{id}/cancelar")
    public OrdenCompra cancelar(@PathVariable("id") long id, @RequestBody CancelacionRequest request) {
        return ordenCompraService.cancelar(id, request.usuarioId(), request.motivo());
    }

    /** Liga recepciones de Inventario con la orden. */
    @PostMapping("/{id}/recepciones")
    public OrdenCompraService.Verificacion ligarRecepciones(@PathVariable("id") long id,
                                                            @RequestBody RecepcionesRequest request) {
        return ordenCompraService.ligarRecepciones(id, request.recepcionIds());
    }

    /** COM-16. */
    @GetMapping("/{id}/verificacion")
    public OrdenCompraService.Verificacion verificar(@PathVariable("id") long id) {
        return ordenCompraService.verificar(id);
    }
}
