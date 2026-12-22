package mx.unam.fca.scvi.inventario.api;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mx.unam.fca.scvi.inventario.aplicacion.AnaquelServicio;
import mx.unam.fca.scvi.inventario.aplicacion.dto.AnaquelRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.AnaquelSolicitudDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * API REST de anaqueles (/api/inventario/anaqueles), historia INV-03.
 * Respuestas de error: 400 si falta un dato o la ubicación no es exactamente
 * una, 404 si la bodega, el almacén o el anaquel no existen y 409 si el
 * pasillo y estante ya están registrados en esa ubicación.

 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@RestController
@RequestMapping("/api/inventario/anaqueles")
@RequiredArgsConstructor
public class AnaquelControlador {

    private final AnaquelServicio anaquelServicio;

    /**
     * Registra un anaquel.
     *
     * @param solicitud pasillo, estante y bodegaId o almacenId.
     * @return anaquel creado.

     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 10-12-2026
     * Fecha modificación: 10-12-2026
     */
    @PostMapping
    public AnaquelRespuestaDto registrarAnaquel(@Valid @RequestBody AnaquelSolicitudDto solicitud) {
        return anaquelServicio.registrarAnaquel(solicitud);
    }

    /**
     * Lista anaqueles, opcionalmente de una bodega o de un almacén.
     *
     * @param bodegaId  filtro opcional.
     * @param almacenId filtro opcional.
     * @return anaqueles encontrados.

     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 10-12-2026
     * Fecha modificación: 10-12-2026
     */
    @GetMapping
    public List<AnaquelRespuestaDto> listarAnaqueles(@RequestParam(required = false) Long bodegaId,
                                                     @RequestParam(required = false) Long almacenId) {
        return anaquelServicio.listarAnaqueles(bodegaId, almacenId);
    }

    /**
     * Obtiene un anaquel por su identificador.
     *
     * @param anaquelId identificador del anaquel.
     * @return anaquel encontrado (404 si no existe).

     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 10-12-2026
     * Fecha modificación: 10-12-2026
     */
    @GetMapping("/{anaquelId}")
    public AnaquelRespuestaDto obtenerAnaquel(@PathVariable Long anaquelId) {
        return anaquelServicio.obtenerAnaquel(anaquelId);
    }
}
