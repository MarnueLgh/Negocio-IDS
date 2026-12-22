package mx.unam.fca.scvi.inventario.api;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mx.unam.fca.scvi.inventario.aplicacion.AlmacenServicio;
import mx.unam.fca.scvi.inventario.aplicacion.dto.AlmacenRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.AlmacenSolicitudDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * API REST para la gestión de almacenes de distribución
 * (/api/inventario/almacenes), historia INV-02.
 * Responsabilidad principal: recibir las peticiones HTTP, validar la entrada
 * con {@code @Valid} y delegar en AlmacenServicio devolviendo DTOs.
 * Respuestas de error: 400 si la entrada es inválida, 404 si el almacén no
 * existe y 409 si el nombre ya está registrado.
 *
 * @author González Cruz Daniel Equipo 3
 * @author González Saucedo Oscar Equipo 1
 * @author Islas López Isis Jezabel Equipo 1
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 07-11-2026
 * Fecha modificación: 26-11-2026
 */
@RestController
@RequestMapping("/api/inventario/almacenes")
@RequiredArgsConstructor
public class AlmacenControlador {

    private final AlmacenServicio almacenServicio;

    /**
     * Registra un nuevo almacén de distribución.
     *
     * @param solicitud datos del almacén recibidos en el cuerpo de la petición.
     * @return DTO del almacén creado, con HTTP 200.
     * @author González Cruz Daniel Equipo 3
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 07-11-2026
     * Fecha modificación: 06-12-2026
     */
    @PostMapping
    public AlmacenRespuestaDto registrarAlmacen(@Valid @RequestBody AlmacenSolicitudDto solicitud) {
        return almacenServicio.registrarAlmacen(solicitud);
    }

    /**
     * Lista todos los almacenes de distribución registrados.
     *
     * @return lista de almacenes, con HTTP 200.
     * @author González Cruz Daniel Equipo 3
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 07-11-2026
     * Fecha modificación: 26-11-2026
     */
    @GetMapping
    public List<AlmacenRespuestaDto> listarAlmacenes() {
        return almacenServicio.listarAlmacenes();
    }

    /**
     * Obtiene un almacén de distribución mediante su identificador único.
     *
     * @param almacenId identificador del almacén que se desea consultar.
     * @return DTO del almacén encontrado, con HTTP 200 (404 si no existe).
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 26-11-2026
     * Fecha modificación: 26-11-2026
     */
    @GetMapping("/{almacenId}")
    public AlmacenRespuestaDto obtenerAlmacen(@PathVariable Long almacenId) {
        return almacenServicio.obtenerAlmacen(almacenId);
    }
}
