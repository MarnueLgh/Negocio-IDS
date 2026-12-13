package mx.unam.fca.scvi.inventario.api;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mx.unam.fca.scvi.inventario.aplicacion.ArticuloServicio;
import mx.unam.fca.scvi.inventario.aplicacion.dto.ArticuloRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.ArticuloSolicitudDto;
import mx.unam.fca.scvi.inventario.dominio.Articulo;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * API REST del catálogo de artículos (/api/inventario/articulos), historias
 * INV-04, INV-06 e INV-08.
 * Responsabilidad principal: recibir las peticiones HTTP, validar la entrada
 * con {@code @Valid} y delegar en ArticuloServicio devolviendo DTOs sin
 * exponer directamente la entidad JPA Articulo. Permite registrar, listar,
 * consultar, modificar precio/costo con motivo y consultar el historial de
 * cambios de precio y costo.
 * Respuestas de error: 400 si la entrada es inválida o no hay cambio real, 404
 * si el artículo no existe y 409 si el código de barras ya está registrado.
 *
 * @author Olvera Ramírez Anuar Manuel Equipo 3
 * @author González Saucedo Oscar Equipo 1
 * @author Islas López Isis Jezabel Equipo 1
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 09-11-2026
 *
 * Fecha modificación: 08-12-2026
 */
@RestController
@RequestMapping("/api/inventario/articulos")
@RequiredArgsConstructor
public class ArticuloControlador {

    private final ArticuloServicio articuloServicio;

    /**
     * Registra un artículo nuevo.
     *
     * @param solicitud datos del artículo en el cuerpo de la petición.
     * @return DTO del artículo guardado, con HTTP 200.
     * @author Olvera Ramírez Anuar Manuel Equipo 3
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 09-11-2026
     * Fecha modificación: 06-12-2026
     */
    @PostMapping
    public ArticuloRespuestaDto registrarArticulo(@Valid @RequestBody ArticuloSolicitudDto solicitud) {
        return articuloServicio.registrarArticulo(solicitud);
    }

    /**
     * Lista los artículos registrados.
     *
     * @return lista de DTOs de artículos, con HTTP 200.
     * @author Olvera Ramírez Anuar Manuel Equipo 3
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 09-11-2026
     * Fecha modificación: 26-11-2026
     */
    @GetMapping
    public List<ArticuloRespuestaDto> listarArticulos() {
        return articuloServicio.listarArticulos();
    }

    /**
     * Obtiene un artículo por su identificador.
     *
     * @param articuloId identificador del artículo.
     * @return DTO del artículo encontrado, con HTTP 200 (404 si no existe).
     * @author Olvera Ramírez Anuar Manuel Equipo 3
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 09-11-2026
     * Fecha modificación: 26-11-2026
     */
    @GetMapping("/{articuloId}")
    public ArticuloRespuestaDto obtenerArticulo(@PathVariable Long articuloId) {
        return articuloServicio.obtenerArticulo(articuloId);
    }
}
