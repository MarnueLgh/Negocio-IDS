package mx.unam.fca.scvi.inventario.api;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mx.unam.fca.scvi.inventario.aplicacion.AjusteInventarioServicio;
import mx.unam.fca.scvi.inventario.aplicacion.dto.AjusteRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.AjusteSolicitudDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * API REST para el ajuste de existencias por discrepancia
 * (/api/inventario/ajustes), historia INV-11.
 * Responsabilidad principal: recibir las peticiones HTTP, validar la entrada
 * con {@code @Valid} y delegar en AjusteInventarioServicio devolviendo DTOs
 * auditables sin exponer entidades JPA.
 * Respuestas de error: 400 si faltan datos obligatorios, la cantidad es
 * inválida o el decremento dejaría existencias negativas; 404 si el artículo,
 * la bodega o el ajuste consultado no existen.
 *
 * @author Islas López Isis Jezabel Equipo 1
 *
 * Fecha creación: 06-12-2026
 *
 * Fecha modificación: 08-12-2026
 */
@RestController
@RequestMapping("/api/inventario/ajustes")
@RequiredArgsConstructor
public class AjusteInventarioControlador {

    private final AjusteInventarioServicio ajusteServicio;

    /**
     * Registra un ajuste de existencias por discrepancia y actualiza el stock
     * del artículo dentro de una sola transacción.
     *
     * @param solicitud datos del ajuste en el cuerpo de la petición.
     * @return DTO del ajuste registrado, con HTTP 200.
     * @author Islas López Isis Jezabel Equipo 1
     *
     * Fecha creación: 06-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @PostMapping
    public AjusteRespuestaDto registrarAjuste(@Valid @RequestBody AjusteSolicitudDto solicitud) {
        return ajusteServicio.registrarAjuste(solicitud);
    }

    /**
     * Lista todos los ajustes de inventario registrados.
     *
     * @return lista de ajustes registrados, con HTTP 200.
     * @author Islas López Isis Jezabel Equipo 1
     *
     * Fecha creación: 06-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @GetMapping
    public List<AjusteRespuestaDto> listarAjustes() {
        return ajusteServicio.listarAjustes();
    }

    /**
     * Obtiene un ajuste registrado por su identificador único.
     *
     * @param ajusteId identificador del ajuste.
     * @return DTO del ajuste encontrado, con HTTP 200 (404 si no existe).
     * @author Islas López Isis Jezabel Equipo 1
     *
     * Fecha creación: 06-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @GetMapping("/{ajusteId}")
    public AjusteRespuestaDto obtenerAjuste(@PathVariable Long ajusteId) {
        return ajusteServicio.obtenerAjuste(ajusteId);
    }

    /**
     * Lista el historial de ajustes realizados a un artículo específico.
     *
     * @param articuloId identificador del artículo.
     * @return lista de ajustes del artículo, con HTTP 200 (404 si el artículo
     *         no existe).
     * @author Islas López Isis Jezabel Equipo 1
     *
     * Fecha creación: 06-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @GetMapping("/articulo/{articuloId}")
    public List<AjusteRespuestaDto> listarAjustesPorArticulo(@PathVariable Long articuloId) {
        return ajusteServicio.listarAjustesPorArticulo(articuloId);
    }
}
