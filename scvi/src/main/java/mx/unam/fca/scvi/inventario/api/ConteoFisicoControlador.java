package mx.unam.fca.scvi.inventario.api;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mx.unam.fca.scvi.inventario.aplicacion.ConteoFisicoServicio;
import mx.unam.fca.scvi.inventario.aplicacion.dto.ConteoFisicoRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.ConteoFisicoSolicitudDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * API REST del inventario físico (/api/inventario/conteos), historia INV-10.
 * Respuestas de error: 400 si faltan datos o la ubicación no es única; 404 si
 * el artículo, la bodega, el almacén o el conteo no existen.

 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@RestController
@RequestMapping("/api/inventario/conteos")
@RequiredArgsConstructor
public class ConteoFisicoControlador {

    private final ConteoFisicoServicio conteoFisicoServicio;

    /**
     * Captura un conteo físico.
     *
     * @param solicitud datos del conteo.
     * @return conteo con stock físico, lógico y diferencia.

     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 10-12-2026
     * Fecha modificación: 10-12-2026
     */
    @PostMapping
    public ConteoFisicoRespuestaDto registrarConteo(@Valid @RequestBody ConteoFisicoSolicitudDto solicitud) {
        return conteoFisicoServicio.registrarConteo(solicitud);
    }

    /**
     * Lista conteos, opcionalmente de un artículo.
     *
     * @param articuloId filtro opcional.
     * @return conteos registrados.

     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 10-12-2026
     * Fecha modificación: 10-12-2026
     */
    @GetMapping
    public List<ConteoFisicoRespuestaDto> listarConteos(@RequestParam(required = false) Long articuloId) {
        return conteoFisicoServicio.listarConteos(articuloId);
    }

    /**
     * Obtiene un conteo por su identificador.
     *
     * @param conteoFisicoId identificador.
     * @return conteo encontrado (404 si no existe).

     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 10-12-2026
     * Fecha modificación: 10-12-2026
     */
    @GetMapping("/{conteoFisicoId}")
    public ConteoFisicoRespuestaDto obtenerConteo(@PathVariable Long conteoFisicoId) {
        return conteoFisicoServicio.obtenerConteo(conteoFisicoId);
    }
}
