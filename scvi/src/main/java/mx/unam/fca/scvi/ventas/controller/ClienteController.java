package mx.unam.fca.scvi.ventas.controller;

import java.math.BigDecimal;
import java.util.List;
import mx.unam.fca.scvi.ventas.model.Cliente;
import mx.unam.fca.scvi.ventas.service.ClienteService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * API REST para registrar, consultar, modificar y dar de baja clientes (/api/clientes).
 * Permite listar los clientes de una zona, buscarlos por nombre o RFC y actualizar su contacto y crédito (V-22).
 * Delega en ClienteService.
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
 *
 * Fecha modificación: 21-12-2026
 *
 * Contacto en caso de fallos: Diego_prmz
 */
@RestController
@RequestMapping("/api/clientes")
public class ClienteController {

    /**
     * Cuerpo JSON con los únicos datos editables en V-22; los que se omiten conservan su valor.
     *
     * @param telefono      nuevo teléfono del cliente.
     * @param contacto      nuevo nombre de contacto; en blanco lo elimina.
     * @param limiteCredito nuevo límite de crédito.
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    public record ActualizacionCliente(String telefono, String contacto, BigDecimal limiteCredito) {
    }

    private final ClienteService clienteService;

    public ClienteController(ClienteService clienteService) {
        this.clienteService = clienteService;
    }

    @GetMapping
    public List<Cliente> listar(@RequestParam(name = "zonaId", required = false) Long zonaId) {
        return zonaId == null ? clienteService.listar() : clienteService.listarPorZona(zonaId);
    }

    /**
     * Busca clientes por nombre o RFC, completo o parcial (GET /api/clientes/buscar?criterio=).
     *
     * @param criterio texto que debe contener el nombre o el RFC.
     * @return clientes que coinciden (HTTP 200).
     * @throws mx.unam.fca.scvi.ventas.common.ReglaNegocioException si el criterio está vacío (HTTP 422).
     * @throws mx.unam.fca.scvi.ventas.common.NoEncontradoException si ningún cliente coincide (HTTP 404).
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @GetMapping("/buscar")
    public List<Cliente> buscarPorNombreORfc(@RequestParam("criterio") String criterio) {
        return clienteService.buscarPorNombreORfc(criterio);
    }

    @GetMapping("/{id}")
    public Cliente obtener(@PathVariable("id") long id) {
        return clienteService.obtener(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Cliente registrar(@RequestBody Cliente cliente) {
        return clienteService.registrar(cliente);
    }

    @PutMapping("/{id}")
    public Cliente modificar(@PathVariable("id") long id, @RequestBody Cliente cliente) {
        return clienteService.modificar(id, cliente);
    }

    /**
     * Actualiza únicamente el teléfono, el contacto y el límite de crédito (PATCH /api/clientes/{id}).
     * Cualquier otro campo del cuerpo se ignora, por lo que el nombre, el RFC y la zona no cambian.
     *
     * @param id    identificador del cliente.
     * @param datos datos por modificar; los omitidos conservan su valor.
     * @return cliente actualizado (HTTP 200).
     * @throws mx.unam.fca.scvi.ventas.common.NoEncontradoException si el cliente no existe (HTTP 404).
     * @throws mx.unam.fca.scvi.ventas.common.ReglaNegocioException si los datos son inválidos (HTTP 422).
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @PatchMapping("/{id}")
    public Cliente actualizarContactoYCredito(@PathVariable("id") long id, @RequestBody ActualizacionCliente datos) {
        return clienteService.actualizarContactoYCredito(id, datos.telefono(), datos.contacto(),
                datos.limiteCredito());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void baja(@PathVariable("id") long id) {
        clienteService.baja(id);
    }
}
