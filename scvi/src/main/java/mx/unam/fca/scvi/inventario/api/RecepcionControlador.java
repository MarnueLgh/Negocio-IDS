package mx.unam.fca.scvi.inventario.api;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mx.unam.fca.scvi.inventario.aplicacion.RecepcionServicio;
import mx.unam.fca.scvi.inventario.aplicacion.dto.RecepcionRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.RecepcionSolicitudDto;
import mx.unam.fca.scvi.inventario.dominio.Recepcion;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * API REST de llegada de mercancía (/api/inventario/recepciones), historias
 * INV-07 e INV-08.
 * Responsabilidad principal: recibir las peticiones HTTP, validar la entrada
 * con {@code @Valid} y delegar en RecepcionServicio. Devuelve DTOs, nunca la
 * entidad Recepcion. Si se recibe costoUnitario distinto al costo actual en
 * estado BUENO, actualiza automáticamente el costo y guarda historial (INV-08).
 * Respuestas de error: 400 si la entrada es inválida o incumple una regla de
 * negocio, y 404 si el artículo o la bodega no existen.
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
@RequestMapping("/api/inventario/recepciones")
@RequiredArgsConstructor
public class RecepcionControlador {

    private final RecepcionServicio recepcionServicio;

    /**
     * Registra una llegada de mercancía a una bodega y actualiza las
     * existencias del artículo.
     *
     * @param solicitud datos de la recepción en el cuerpo de la petición.
     * @return recepción guardada, con HTTP 200.
     * @author Olvera Ramírez Anuar Manuel Equipo 3
     * @author Islas López Isis Jezabel Equipo 1
     *
     * Fecha creación: 09-11-2026
     * Fecha modificación: 06-12-2026
     */
    @PostMapping
    public RecepcionRespuestaDto registrarRecepcion(@Valid @RequestBody RecepcionSolicitudDto solicitud) {
        return recepcionServicio.registrarRecepcion(solicitud);
    }

    /**
     * Lista las recepciones registradas.
     *
     * @return lista de recepciones, con HTTP 200.
     * @author Olvera Ramírez Anuar Manuel Equipo 3
     *
     * Fecha creación: 09-11-2026
     * Fecha modificación: 09-11-2026
     */
    @GetMapping
    public List<RecepcionRespuestaDto> listarRecepciones() {
        return recepcionServicio.listarRecepciones();
    }
}
