package mx.unam.fca.scvi.inventario.controlador;

import mx.unam.fca.scvi.inventario.modelo.Bodega;
import mx.unam.fca.scvi.inventario.servicio.BodegaServicio;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Endpoints REST para exponer las operaciones de Bodegas (Historia INV-01).
 *
 * Subsistema: Inventario.
 *
 * @author González Cruz Daniel Equipo 3
 *
 * Fecha creación: 10-11-2026
 *
 * Fecha modificación: 08-12-2026
 */
@RestController
@RequestMapping("/api/bodegas")
public class BodegaControlador {

    private final BodegaServicio bodegaServicio;

    @Autowired
    public BodegaControlador(BodegaServicio bodegaServicio) {
        this.bodegaServicio = bodegaServicio;
    }

    /**
     * Registra una bodega nueva.
     *
     * @param bodega datos de la bodega.
     * @return HTTP 201 con la bodega creada o HTTP 400 si los datos son inválidos o el nombre ya existe.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @PostMapping
    public ResponseEntity<?> registrar(@RequestBody Bodega bodega) {
        try {
            Bodega nuevaBodega = bodegaServicio.registrarBodega(bodega);
            return new ResponseEntity<>(nuevaBodega, HttpStatus.CREATED);
        } catch (IllegalArgumentException e) {
            return new ResponseEntity<>(e.getMessage(), HttpStatus.BAD_REQUEST);
        }
    }

    /**
     * Lista las bodegas registradas.
     *
     * @return HTTP 200 con la lista de bodegas.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @GetMapping
    public ResponseEntity<List<Bodega>> listar() {
        return new ResponseEntity<>(bodegaServicio.listarBodegas(), HttpStatus.OK);
    }

    /**
     * Consulta una bodega por su identificador.
     *
     * @param id identificador de la bodega.
     * @return HTTP 200 con la bodega o HTTP 404 si no existe.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> consultar(@PathVariable Long id) {
        try {
            Bodega bodega = bodegaServicio.consultarBodega(id);
            return new ResponseEntity<>(bodega, HttpStatus.OK);
        } catch (IllegalArgumentException e) {
            return new ResponseEntity<>(e.getMessage(), HttpStatus.NOT_FOUND);
        }
    }
}
