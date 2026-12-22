package mx.unam.fca.scvi.compras.api;

import java.time.LocalDate;
import mx.unam.fca.scvi.compras.aplicacion.PagoProveedorService;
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
 * API REST de pagos a proveedores.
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
@RequestMapping("/api/pagos-proveedores")
public class PagoProveedorController {

    private final PagoProveedorService pagoProveedorService;

    public PagoProveedorController(PagoProveedorService pagoProveedorService) {
        this.pagoProveedorService = pagoProveedorService;
    }

    /** COM-31. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PagoProveedorService.Resultado registrar(@RequestBody PagoProveedorService.Solicitud solicitud) {
        return pagoProveedorService.registrar(solicitud);
    }

    /** COM-32. */
    @GetMapping("/{id}")
    public PagoProveedorService.Resultado obtener(@PathVariable("id") long id) {
        return pagoProveedorService.obtener(id);
    }

    /** COM-33. */
    @GetMapping
    public PagoProveedorService.Consulta consultar(@RequestParam(name = "proveedorId", required = false)
            Long proveedorId,
            @RequestParam(name = "proveedor", required = false) String proveedor,
            @RequestParam("desde") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam("hasta") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return pagoProveedorService.consultar(proveedorId, proveedor, desde, hasta);
    }
}
