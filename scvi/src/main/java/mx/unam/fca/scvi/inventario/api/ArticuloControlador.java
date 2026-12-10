package mx.unam.fca.scvi.inventario.api;

import org.springframework.web.bind.annotation.RequestParam;
import mx.unam.fca.scvi.inventario.aplicacion.dto.ArticuloBajaSolicitudDto;
import org.springframework.web.bind.annotation.PatchMapping;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mx.unam.fca.scvi.inventario.aplicacion.ArticuloServicio;
import mx.unam.fca.scvi.inventario.aplicacion.dto.ArticuloPrecioCostoSolicitudDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.ArticuloRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.ArticuloSolicitudDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.HistorialPrecioCostoRespuestaDto;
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
     * Consulta de inventario con filtros opcionales (INV-12), por ejemplo
     * /api/inventario/articulos/consulta?marca=Lala&diasCaducidad=15.
     * Responde 400 si diasCaducidad es negativo.
     *
     * @param articuloId    ID exacto, opcional.
     * @param nombre        parte del nombre, opcional.
     * @param proveedor     parte del proveedor, opcional.
     * @param marca         parte de la marca, opcional.
     * @param diasCaducidad perecederos que caducan en esos días, opcional.
     * @return artículos encontrados con sus existencias, con HTTP 200.
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 10-12-2026
     * Fecha modificación: 10-12-2026
     */
    @GetMapping("/consulta")
    public List<ArticuloRespuestaDto> consultarArticulos(
            @RequestParam(required = false) Long articuloId,
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) String proveedor,
            @RequestParam(required = false) String marca,
            @RequestParam(required = false) Integer diasCaducidad) {
        return articuloServicio.consultarArticulos(articuloId, nombre, proveedor, marca, diasCaducidad);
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

    /**
     * Modifica el precio y/o el costo de un artículo activo registrando el
     * motivo obligatorio en el historial (historia INV-06). No permite editar
     * existencias.
     *
     * @param articuloId identificador del artículo a modificar.
     * @param solicitud  nuevos valores de precio/costo y motivo obligatorio.
     * @return DTO del artículo actualizado, con HTTP 200 (400 si los datos son
     *         inválidos o no hay cambios; 404 si el artículo no existe).
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @PutMapping("/{articuloId}/precio-costo")
    public ArticuloRespuestaDto actualizarPrecioCosto(
            @PathVariable Long articuloId,
            @Valid @RequestBody ArticuloPrecioCostoSolicitudDto solicitud) {
        return articuloServicio.actualizarPrecioCosto(articuloId, solicitud);
    }

    /**
     * Consulta el historial de cambios de precio y costo (manuales de INV-06 y
     * por restock de INV-08) de un artículo específico.
     *
     * @param articuloId identificador del artículo cuyo historial se consulta.
     * @return lista de registros históricos del más reciente al más antiguo,
     *         con HTTP 200 (404 si el artículo no existe).
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @GetMapping("/{articuloId}/historial-precio-costo")
    public List<HistorialPrecioCostoRespuestaDto> listarHistorialPrecioCosto(@PathVariable Long articuloId) {
        return articuloServicio.listarHistorialPrecioCosto(articuloId);
    }

    /**
     * Da de baja lógica un artículo (INV-05). Responde 404 si no existe y
     * 400 si ya estaba dado de baja o falta el motivo.
     *
     * @param articuloId identificador del artículo.
     * @param solicitud  motivo de la baja.
     * @return artículo actualizado con activo = false.
     * @author Islas López Isis Jezabel Equipo 1
     *
     * Fecha creación: 10-12-2026
     * Fecha modificación: 10-12-2026
     */
    @PatchMapping("/{articuloId}/baja")
    public ArticuloRespuestaDto darDeBajaArticulo(
            @PathVariable Long articuloId,
            @Valid @RequestBody ArticuloBajaSolicitudDto solicitud) {
        return articuloServicio.darDeBajaArticulo(articuloId, solicitud);
    }
}
