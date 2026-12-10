package mx.unam.fca.scvi.seguridad.api;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.log4j.Log4j2;
import org.apache.logging.log4j.ThreadContext;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * Primer filtro de la tubería (patrón Tuberías y Filtros, Unidad 2): le da a
 * cada petición un identificador de correlación, lo agrega a la bitácora y a
 * la respuesta, y registra cuánto tardó. Con eso se sigue una petición
 * completa en el log aunque pase por varios subsistemas.
 *
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@Log4j2
public class TrazabilidadFiltro extends OncePerRequestFilter {

    /** Cabecera con la que viaja el identificador de la petición. */
    public static final String CABECERA_CORRELACION = "X-Id-Correlacion";
    private static final String CLAVE_LOG = "idCorrelacion";

    @Override
    protected void doFilterInternal(HttpServletRequest peticion, HttpServletResponse respuesta,
                                    FilterChain cadena) throws ServletException, IOException {
        String idCorrelacion = peticion.getHeader(CABECERA_CORRELACION);
        if (idCorrelacion == null || idCorrelacion.isBlank()) {
            idCorrelacion = UUID.randomUUID().toString();
        }
        long inicio = System.currentTimeMillis();
        ThreadContext.put(CLAVE_LOG, idCorrelacion);
        respuesta.setHeader(CABECERA_CORRELACION, idCorrelacion);
        try {
            cadena.doFilter(peticion, respuesta);
        } finally {
            log.info("{} {} -> {} en {} ms", peticion.getMethod(), peticion.getRequestURI(),
                    respuesta.getStatus(), System.currentTimeMillis() - inicio);
            ThreadContext.remove(CLAVE_LOG);
        }
    }
}
