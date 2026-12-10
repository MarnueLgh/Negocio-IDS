package mx.unam.fca.scvi.seguridad.api;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.log4j.Log4j2;
import mx.unam.fca.scvi.seguridad.aplicacion.TokenServicio;
import mx.unam.fca.scvi.seguridad.aplicacion.UsuarioServicio;
import mx.unam.fca.scvi.seguridad.aplicacion.excepcion.AccesoDenegadoExcepcion;
import mx.unam.fca.scvi.seguridad.aplicacion.excepcion.CredencialesInvalidasExcepcion;
import mx.unam.fca.scvi.seguridad.dominio.Subsistema;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

/**
 * Segundo filtro de la tubería: revisa el token de las rutas protegidas y que
 * el perfil del usuario pertenezca al subsistema de la ruta (SEG-04). Si algo
 * falla, corta la cadena y responde 401 o 403 sin llegar al controlador
 * (variante cadena de responsabilidad, Unidad 2).
 *
 * Solo revisa las rutas listadas en scvi.seguridad.rutas-protegidas; cada
 * equipo agrega las suyas cuando esté listo, así no se rompen los demás
 * subsistemas. El subsistema se toma del segundo segmento de la ruta:
 * /api/inventario/... corresponde a INVENTARIO.
 *
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
@Log4j2
public class AutenticacionFiltro extends OncePerRequestFilter {

    private static final String PREFIJO_TOKEN = "Bearer ";

    private final TokenServicio tokenServicio;
    private final UsuarioServicio usuarioServicio;
    private final List<String> rutasProtegidas;

    /**
     * @param tokenServicio   valida la firma y vigencia del token.
     * @param usuarioServicio valida que el perfil tenga acceso al subsistema.
     * @param rutasProtegidas prefijos de ruta que exigen token.
     */
    public AutenticacionFiltro(TokenServicio tokenServicio, UsuarioServicio usuarioServicio,
                               @Value("${scvi.seguridad.rutas-protegidas:}") String[] rutasProtegidas) {
        this.tokenServicio = tokenServicio;
        this.usuarioServicio = usuarioServicio;
        this.rutasProtegidas = Arrays.stream(rutasProtegidas).map(String::trim).filter(r -> !r.isEmpty()).toList();
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest peticion) {
        String ruta = peticion.getRequestURI();
        return rutasProtegidas.stream().noneMatch(ruta::startsWith);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest peticion, HttpServletResponse respuesta,
                                    FilterChain cadena) throws ServletException, IOException {
        String cabecera = peticion.getHeader("Authorization");
        try {
            if (cabecera == null || !cabecera.startsWith(PREFIJO_TOKEN)) {
                throw new CredencialesInvalidasExcepcion("Falta el token en la cabecera Authorization");
            }
            String nombreUsuario = tokenServicio.validarToken(cabecera.substring(PREFIJO_TOKEN.length()));
            usuarioServicio.validarAcceso(nombreUsuario, subsistemaDeRuta(peticion.getRequestURI()));
        } catch (CredencialesInvalidasExcepcion excepcion) {
            rechazar(respuesta, HttpStatus.UNAUTHORIZED, excepcion.getMessage());
            return;
        } catch (AccesoDenegadoExcepcion excepcion) {
            rechazar(respuesta, HttpStatus.FORBIDDEN, excepcion.getMessage());
            return;
        }
        cadena.doFilter(peticion, respuesta);
    }

    /**
     * Obtiene el subsistema a partir de la ruta, por ejemplo /api/inventario/articulos.
     *
     * @param ruta URI de la petición.
     * @return subsistema dueño de la ruta.
     */
    static Subsistema subsistemaDeRuta(String ruta) {
        String[] segmentos = ruta.split("/");
        if (segmentos.length < 3) {
            throw new AccesoDenegadoExcepcion("La ruta " + ruta + " no pertenece a ningún subsistema");
        }
        try {
            return Subsistema.valueOf(segmentos[2].toUpperCase());
        } catch (IllegalArgumentException excepcion) {
            throw new AccesoDenegadoExcepcion("La ruta " + ruta + " no pertenece a ningún subsistema");
        }
    }

    private void rechazar(HttpServletResponse respuesta, HttpStatus estado, String mensaje) throws IOException {
        log.warn("Petición rechazada ({}): {}", estado.value(), mensaje);
        respuesta.setStatus(estado.value());
        respuesta.setContentType(MediaType.APPLICATION_JSON_VALUE);
        respuesta.setCharacterEncoding("UTF-8");
        respuesta.getWriter().write("{\"estado\":" + estado.value() + ",\"mensaje\":\""
                + mensaje.replace("\"", "'") + "\"}");
    }
}
