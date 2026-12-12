package mx.unam.fca.scvi.ventas.controller;

import java.util.List;
import mx.unam.fca.scvi.ventas.model.Pedido;
import mx.unam.fca.scvi.ventas.model.ResumenPedido;
import mx.unam.fca.scvi.ventas.model.SentidoOrden;
import mx.unam.fca.scvi.ventas.service.PedidoService;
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
 * API REST para crear, consultar, entregar y cancelar pedidos (/api/pedidos).
 * Delega en PedidoService.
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
@RestController
@RequestMapping("/api/pedidos")
public class PedidoController {

    private final PedidoService pedidoService;

    public PedidoController(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PedidoService.Resultado crear(@RequestBody PedidoService.Solicitud solicitud) {
        return pedidoService.crear(solicitud);
    }

    /**
     * Lista todos los pedidos, en cualquier estado, por fecha del pedido (GET /api/pedidos?orden=).
     *
     * @param sentido ASCENDENTE o DESCENDENTE; si se omite, primero los más recientes.
     * @return resumen de cada pedido (HTTP 200).
     * @throws mx.unam.fca.scvi.ventas.common.NoEncontradoException si no hay pedidos registrados (HTTP 404).
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @GetMapping
    public List<ResumenPedido> listar(
            @RequestParam(name = "orden", defaultValue = "DESCENDENTE") SentidoOrden sentido) {
        return pedidoService.listar(sentido);
    }

    @GetMapping("/{id}")
    public PedidoService.Resultado obtener(@PathVariable("id") long id) {
        return pedidoService.obtener(id);
    }

    @PostMapping("/{id}/entregar")
    public PedidoService.Resultado entregar(@PathVariable("id") long id) {
        return pedidoService.entregar(id);
    }

    @PostMapping("/{id}/cancelar")
    public Pedido cancelar(@PathVariable("id") long id) {
        return pedidoService.cancelar(id);
    }
}
