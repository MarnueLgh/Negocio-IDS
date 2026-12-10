package mx.unam.fca.scvi.seguridad.aplicacion;

import mx.unam.fca.scvi.seguridad.aplicacion.excepcion.CredencialesInvalidasExcepcion;
import mx.unam.fca.scvi.seguridad.dominio.Perfil;
import mx.unam.fca.scvi.seguridad.dominio.Subsistema;
import mx.unam.fca.scvi.seguridad.dominio.Usuario;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Pruebas unitarias de TokenServicio: el token debe identificar al usuario,
 * rechazarse si alguien lo modifica y dejar de servir cuando vence.
 *
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
class TokenServicioTest {

    private static final Instant AHORA = Instant.parse("2026-12-10T12:00:00Z");

    private final Usuario usuario = Usuario.builder().nombreUsuario("zuri")
            .perfil(Perfil.builder().nombre("ALMACENISTA").subsistema(Subsistema.INVENTARIO).build())
            .build();

    private TokenServicio servicioEn(Instant instante) {
        return new TokenServicio("clave-de-pruebas", 60, Clock.fixed(instante, ZoneOffset.UTC));
    }

    @Test
    void validarToken_tokenRecienGenerado_devuelveNombreUsuario() {
        String token = servicioEn(AHORA).generarToken(usuario);

        assertEquals("zuri", servicioEn(AHORA).validarToken(token));
    }

    @Test
    void validarToken_firmaAlterada_lanzaCredencialesInvalidas() {
        String token = servicioEn(AHORA).generarToken(usuario);
        String alterado = token.substring(0, token.length() - 2) + "xx";

        assertThrows(CredencialesInvalidasExcepcion.class, () -> servicioEn(AHORA).validarToken(alterado));
    }

    @Test
    void validarToken_despuesDeUnaHora_lanzaCredencialesInvalidas() {
        String token = servicioEn(AHORA).generarToken(usuario);

        assertThrows(CredencialesInvalidasExcepcion.class,
                () -> servicioEn(AHORA.plusSeconds(61 * 60)).validarToken(token));
    }

    @Test
    void validarToken_textoSinFormato_lanzaCredencialesInvalidas() {
        assertThrows(CredencialesInvalidasExcepcion.class, () -> servicioEn(AHORA).validarToken("abc"));
    }
}
