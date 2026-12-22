package mx.unam.fca.scvi.compras.api;

import java.time.LocalDate;
import mx.unam.fca.scvi.compras.dominio.CuentaPorPagar;
import mx.unam.fca.scvi.compras.aplicacion.CuentaPorPagarService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * API REST de cuentas por pagar.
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
@RequestMapping("/api/cuentas-por-pagar")
public class CuentaPorPagarController {

    /** Cuerpo de una cancelación: quién cancela y por qué. */
    public record CancelacionRequest(Long usuarioId, String motivo) {
    }

    private final CuentaPorPagarService cuentaPorPagarService;

    public CuentaPorPagarController(CuentaPorPagarService cuentaPorPagarService) {
        this.cuentaPorPagarService = cuentaPorPagarService;
    }

    /** COM-29, COM-30 y lista previa a un pago (COM-31). */
    @GetMapping
    public CuentaPorPagarService.Consulta pendientes(@RequestParam(name = "proveedorId", required = false)
            Long proveedorId,
            @RequestParam(name = "proveedor", required = false) String proveedor,
            @RequestParam(name = "desde", required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(name = "hasta", required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return cuentaPorPagarService.pendientes(proveedorId, proveedor, desde, hasta);
    }

    /** COM-27. */
    @GetMapping("/{id}")
    public CuentaPorPagar obtener(@PathVariable("id") long id) {
        return cuentaPorPagarService.obtener(id);
    }

    /** COM-28. */
    @PostMapping("/{id}/cancelar")
    public CuentaPorPagar cancelar(@PathVariable("id") long id, @RequestBody CancelacionRequest request) {
        return cuentaPorPagarService.cancelar(id, request.usuarioId(), request.motivo());
    }
}
