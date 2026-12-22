package mx.unam.fca.scvi.compras.api;

import jakarta.validation.Valid;
import java.util.List;
import mx.unam.fca.scvi.compras.dominio.ArticuloCompra;
import mx.unam.fca.scvi.compras.dominio.Proveedor;
import mx.unam.fca.scvi.compras.aplicacion.ProveedorService;
import mx.unam.fca.scvi.inventario.aplicacion.dto.ArticuloSolicitudDto;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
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
 * API REST de proveedores y sus artículos.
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
@RequestMapping("/api/proveedores")
public class ProveedorController {

    private final ProveedorService proveedorService;

    public ProveedorController(ProveedorService proveedorService) {
        this.proveedorService = proveedorService;
    }

    /** COM-05. */
    @GetMapping
    public List<ProveedorService.Resumen> listar() {
        return proveedorService.listar();
    }

    /** COM-04: búsqueda por nombre. */
    @GetMapping("/buscar")
    public List<Proveedor> buscar(@RequestParam(name = "nombre") String nombre) {
        return proveedorService.buscarPorNombre(nombre);
    }

    /** COM-07. */
    @GetMapping("/bajo-stock")
    public List<ArticuloCompra> bajoStock(@RequestParam(name = "proveedorId", required = false) Long proveedorId) {
        return proveedorService.bajoStock(proveedorId);
    }

    /** COM-04: ficha por identificador. */
    @GetMapping("/{id}")
    public Proveedor obtener(@PathVariable("id") long id) {
        return proveedorService.obtener(id);
    }

    /** COM-01. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Proveedor registrar(@RequestBody Proveedor proveedor) {
        return proveedorService.registrar(proveedor);
    }

    /** COM-02. */
    @PutMapping("/{id}")
    public Proveedor modificar(@PathVariable("id") long id, @RequestBody Proveedor proveedor) {
        return proveedorService.modificar(id, proveedor);
    }

    /** COM-03. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void baja(@PathVariable("id") long id, @RequestParam(name = "usuarioId") Long usuarioId) {
        proveedorService.baja(id, usuarioId);
    }

    /** COM-06. */
    @GetMapping("/{id}/articulos")
    public List<ArticuloCompra> articulos(@PathVariable("id") long id) {
        return proveedorService.articulos(id);
    }

    /** COM-09. */
    @PostMapping("/{id}/articulos")
    @ResponseStatus(HttpStatus.CREATED)
    public ArticuloCompra registrarArticulo(@PathVariable("id") long id,
                                            @Valid @RequestBody ArticuloSolicitudDto solicitud) {
        return proveedorService.registrarArticulo(id, solicitud);
    }
}
