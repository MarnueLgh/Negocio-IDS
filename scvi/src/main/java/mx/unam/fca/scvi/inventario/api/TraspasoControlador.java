package mx.unam.fca.scvi.inventario.api;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mx.unam.fca.scvi.inventario.aplicacion.ExistenciaUbicacionServicio;
import mx.unam.fca.scvi.inventario.aplicacion.TraspasoServicio;
import mx.unam.fca.scvi.inventario.aplicacion.dto.ExistenciaUbicacionRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.TraspasoRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.TraspasoSolicitudDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * API REST de traspasos (/api/inventario/traspasos), historia INV-09, y
 * consulta de existencias por ubicación de un artículo.
 * Respuestas de error: 400 si faltan datos, el origen no es único, origen y
 * destino son el mismo almacén o no hay existencias suficientes; 404 si el
 * artículo, la bodega, el almacén o el traspaso no existen.

 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@RestController
@RequestMapping("/api/inventario/traspasos")
@RequiredArgsConstructor
public class TraspasoControlador {

    private final TraspasoServicio traspasoServicio;
    private final ExistenciaUbicacionServicio existenciaUbicacionServicio;

    /**
     * Registra un traspaso.
     *
     * @param solicitud datos del traspaso.
     * @return traspaso registrado con las existencias resultantes.

     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 10-12-2026
     * Fecha modificación: 10-12-2026
     */
    @PostMapping
    public TraspasoRespuestaDto registrarTraspaso(@Valid @RequestBody TraspasoSolicitudDto solicitud) {
        return traspasoServicio.registrarTraspaso(solicitud);
    }

    /**
     * Lista los traspasos registrados.
     *
     * @return traspasos del más reciente al más antiguo.

     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 10-12-2026
     * Fecha modificación: 10-12-2026
     */
    @GetMapping
    public List<TraspasoRespuestaDto> listarTraspasos() {
        return traspasoServicio.listarTraspasos();
    }

    /**
     * Obtiene un traspaso por su identificador.
     *
     * @param traspasoId identificador.
     * @return traspaso encontrado (404 si no existe).

     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 10-12-2026
     * Fecha modificación: 10-12-2026
     */
    @GetMapping("/{traspasoId}")
    public TraspasoRespuestaDto obtenerTraspaso(@PathVariable Long traspasoId) {
        return traspasoServicio.obtenerTraspaso(traspasoId);
    }

    /**
     * Existencias de un artículo en cada bodega y almacén.
     *
     * @param articuloId artículo.
     * @return existencias por ubicación.

     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 10-12-2026
     * Fecha modificación: 10-12-2026
     */
    @GetMapping("/existencias/{articuloId}")
    public List<ExistenciaUbicacionRespuestaDto> listarExistenciasPorUbicacion(@PathVariable Long articuloId) {
        return existenciaUbicacionServicio.listarPorArticulo(articuloId);
    }
}
