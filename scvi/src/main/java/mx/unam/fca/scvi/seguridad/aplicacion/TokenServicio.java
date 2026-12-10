package mx.unam.fca.scvi.seguridad.aplicacion;

import lombok.extern.log4j.Log4j2;
import mx.unam.fca.scvi.seguridad.aplicacion.excepcion.CredencialesInvalidasExcepcion;
import mx.unam.fca.scvi.seguridad.dominio.Usuario;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.util.Base64;

/**
 * Genera y valida el token que el cliente manda en cada petición.
 * Responsabilidad principal: que el servidor sea sin estado (Unidad 2): no
 * se guarda ninguna sesión; el token lleva el usuario, su subsistema y la
 * hora en que vence, firmados con HMAC-SHA256 para que no se puedan alterar.
 * Se usa javax.crypto de Java para no agregar dependencias externas.
 *
 * Formato: base64url(nombreUsuario|subsistema|venceEnSegundos).base64url(firma)
 *
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@Service
@Log4j2
public class TokenServicio {

    private static final String ALGORITMO = "HmacSHA256";
    private static final Base64.Encoder CODIFICADOR = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODIFICADOR = Base64.getUrlDecoder();

    private final byte[] secreto;
    private final long minutosVigencia;
    private final Clock reloj;

    /**
     * @param secreto         clave para firmar, viene de la configuración.
     * @param minutosVigencia minutos que dura un token.
     */
    @Autowired
    public TokenServicio(@Value("${scvi.seguridad.secreto-token}") String secreto,
                         @Value("${scvi.seguridad.minutos-token:60}") long minutosVigencia) {
        this(secreto, minutosVigencia, Clock.systemUTC());
    }

    TokenServicio(String secreto, long minutosVigencia, Clock reloj) {
        this.secreto = secreto.getBytes(StandardCharsets.UTF_8);
        this.minutosVigencia = minutosVigencia;
        this.reloj = reloj;
    }

    /**
     * Genera el token de un usuario que ya inició sesión.
     *
     * @param usuario usuario autenticado.
     * @return token firmado.
     */
    public String generarToken(Usuario usuario) {
        long vence = reloj.instant().getEpochSecond() + minutosVigencia * 60;
        String datos = usuario.getNombreUsuario() + "|" + usuario.getPerfil().getSubsistema() + "|" + vence;
        String datosCodificados = CODIFICADOR.encodeToString(datos.getBytes(StandardCharsets.UTF_8));
        return datosCodificados + "." + CODIFICADOR.encodeToString(firmar(datosCodificados));
    }

    /**
     * Revisa firma y vigencia del token.
     *
     * @param token valor recibido en la cabecera Authorization.
     * @return nombre de usuario dueño del token.
     * @throws CredencialesInvalidasExcepcion si el token está alterado, mal formado o vencido.
     */
    public String validarToken(String token) {
        String[] partes = token == null ? new String[0] : token.split("\\.");
        if (partes.length != 2) {
            throw new CredencialesInvalidasExcepcion("Token mal formado");
        }
        try {
            byte[] firmaRecibida = DECODIFICADOR.decode(partes[1]);
            if (!MessageDigest.isEqual(firmar(partes[0]), firmaRecibida)) {
                throw new CredencialesInvalidasExcepcion("La firma del token no es válida");
            }
            String[] datos = new String(DECODIFICADOR.decode(partes[0]), StandardCharsets.UTF_8).split("\\|");
            if (Long.parseLong(datos[2]) < reloj.instant().getEpochSecond()) {
                throw new CredencialesInvalidasExcepcion("El token ya venció, inicie sesión de nuevo");
            }
            return datos[0];
        } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException excepcion) {
            throw new CredencialesInvalidasExcepcion("Token mal formado", excepcion);
        }
    }

    private byte[] firmar(String datos) {
        try {
            Mac mac = Mac.getInstance(ALGORITMO);
            mac.init(new SecretKeySpec(secreto, ALGORITMO));
            return mac.doFinal(datos.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException excepcion) {
            throw new IllegalStateException("No se pudo firmar el token", excepcion);
        }
    }
}
