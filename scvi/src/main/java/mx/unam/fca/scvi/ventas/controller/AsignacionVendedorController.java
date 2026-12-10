package mx.unam.fca.scvi.ventas.controller;

import mx.unam.fca.scvi.ventas.service.AsignacionVendedorService;
import mx.unam.fca.scvi.ventas.service.AsignacionVendedorService.VendedorAsignado;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * API REST para consultar, asignar y quitar el vendedor de un cliente (/api/clientes/{id}/vendedor, V-04).
 * Delega en AsignacionVendedorService.
 *
 * Subsistema: Ventas.
 *
 * @author González Cruz Daniel Equipo 3
 *
 * Fecha creación: 08-12-2026
 *
 * Fecha modificación: 08-12-2026
 */
@RestController
@RequestMapping("/api/clientes/{id}/vendedor")
public class AsignacionVendedorController {

    /**
     * Cuerpo JSON para asignar un vendedor.
     *
     * @param vendedorId identificador del vendedor.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    public record AsignacionRequest(Long vendedorId) {
    }

    private final AsignacionVendedorService asignacionService;

    /**
     * Crea el controlador con su servicio.
     *
     * @param asignacionService servicio de asignación de vendedores.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    public AsignacionVendedorController(AsignacionVendedorService asignacionService) {
        this.asignacionService = asignacionService;
    }

    /**
     * Consulta el vendedor asignado a un cliente.
     *
     * @param id identificador del cliente.
     * @return vendedor asignado (HTTP 200).
     * @throws mx.unam.fca.scvi.ventas.common.NoEncontradoException si el cliente no existe, no tiene vendedor
     * asignado o su asignación ya no es válida (HTTP 404).
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @GetMapping
    public VendedorAsignado consultar(@PathVariable("id") long id) {
        return asignacionService.consultarVendedor(id);
    }

    /**
     * Asigna un vendedor a un cliente o sustituye al que tenía.
     *
     * @param id      identificador del cliente.
     * @param request vendedor por asignar.
     * @return vendedor asignado (HTTP 200).
     * @throws mx.unam.fca.scvi.ventas.common.NoEncontradoException si el cliente o el vendedor no existen (HTTP 404).
     * @throws mx.unam.fca.scvi.ventas.common.ReglaNegocioException si la asignación no es válida (HTTP 422).
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @PutMapping
    public VendedorAsignado asignar(@PathVariable("id") long id, @RequestBody AsignacionRequest request) {
        return asignacionService.asignarVendedor(id, request.vendedorId());
    }

    /**
     * Quita el vendedor asignado a un cliente (HTTP 204).
     *
     * @param id identificador del cliente.
     * @throws mx.unam.fca.scvi.ventas.common.NoEncontradoException si el cliente no existe (HTTP 404).
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable("id") long id) {
        asignacionService.eliminarAsignacion(id);
    }
}
