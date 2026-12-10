package mx.unam.fca.scvi.inventario.api;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mx.unam.fca.scvi.inventario.aplicacion.BodegaServicio;
import mx.unam.fca.scvi.inventario.aplicacion.dto.BodegaRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.BodegaSolicitudDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * API REST para la gestión de bodegas (/api/inventario/bodegas), historia
 * INV-01.
 * Responsabilidad principal: recibir las peticiones HTTP, validar la entrada
 * con {@code @Valid} y delegar en BodegaServicio devolviendo DTOs.
 * Respuestas de error: 400 si la entrada es inválida, 404 si la bodega no
 * existe y 409 si el nombre ya está registrado.
 *
 * @author González Cruz Daniel Equipo 3
 * @author González Saucedo Oscar Equipo 1
 * @author Islas López Isis Jezabel Equipo 1
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 09-11-2026
 * Fecha modificación: 26-11-2026
 */
@RestController
@RequestMapping("/api/inventario/bodegas")
@RequiredArgsConstructor
public class BodegaControlador {

    private final BodegaServicio bodegaServicio;

    /**
     * Registra una nueva bodega de recepción de mercancía.
     *
     * @param solicitud datos de la bodega recibidos en el cuerpo de la
     *                  petición.
     * @return DTO de la bodega creada, con HTTP 200.
     * @author González Cruz Daniel Equipo 3
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 09-11-2026
     * Fecha modificación: 06-12-2026
     */
    @PostMapping
    public BodegaRespuestaDto registrarBodega(@Valid @RequestBody BodegaSolicitudDto solicitud) {
        return bodegaServicio.registrarBodega(solicitud);
    }

    /**
     * Lista todas las bodegas registradas.
     *
     * @return lista de bodegas, con HTTP 200.
     * @author González Cruz Daniel Equipo 3
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 09-11-2026
     * Fecha modificación: 26-11-2026
     */
    @GetMapping
    public List<BodegaRespuestaDto> listarBodegas() {
        return bodegaServicio.listarBodegas();
    }

    /**
     * Obtiene una bodega registrada mediante su identificador único.
     *
     * @param bodegaId identificador de la bodega que se desea consultar.
     * @return DTO de la bodega encontrada, con HTTP 200 (404 si no existe).
     * @author González Cruz Daniel Equipo 3
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 09-11-2026
     * Fecha modificación: 26-11-2026
     */
    @GetMapping("/{bodegaId}")
    public BodegaRespuestaDto obtenerBodega(@PathVariable Long bodegaId) {
        return bodegaServicio.obtenerBodega(bodegaId);
    }
}
