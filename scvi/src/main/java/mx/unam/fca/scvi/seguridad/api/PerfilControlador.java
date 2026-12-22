package mx.unam.fca.scvi.seguridad.api;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mx.unam.fca.scvi.seguridad.aplicacion.PerfilServicio;
import mx.unam.fca.scvi.seguridad.aplicacion.dto.PerfilSolicitudDto;
import mx.unam.fca.scvi.seguridad.dominio.Perfil;
import mx.unam.fca.scvi.seguridad.dominio.Subsistema;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * API REST de perfiles del subsistema de Seguridad.
 * Responsabilidad principal: permitir que cada equipo registre y consulte los
 * perfiles de su subsistema.
 *
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@RestController
@RequestMapping("/api/seguridad/perfiles")
@RequiredArgsConstructor
public class PerfilControlador {

    private final PerfilServicio perfilServicio;

    /**
     * Registra un perfil nuevo.
     *
     * @param solicitud datos del perfil.
     * @return perfil creado, con HTTP 201.
     * @author González de Santiago Zurisadai Equipo 1
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Perfil registrarPerfil(@Valid @RequestBody PerfilSolicitudDto solicitud) {
        return perfilServicio.registrarPerfil(solicitud);
    }

    /**
     * Lista los perfiles, opcionalmente filtrados por subsistema.
     *
     * @param subsistema filtro opcional, por ejemplo INVENTARIO.
     * @return lista de perfiles, con HTTP 200.
     * @author González de Santiago Zurisadai Equipo 1
     */
    @GetMapping
    public List<Perfil> listarPerfiles(@RequestParam(required = false) Subsistema subsistema) {
        return perfilServicio.listarPerfiles(subsistema);
    }
}
