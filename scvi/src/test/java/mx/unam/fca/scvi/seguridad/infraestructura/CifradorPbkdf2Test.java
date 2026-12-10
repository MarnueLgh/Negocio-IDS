package mx.unam.fca.scvi.seguridad.infraestructura;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas unitarias del cifrado de contraseñas.
 *
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
class CifradorPbkdf2Test {

    private final CifradorPbkdf2 cifrador = new CifradorPbkdf2();

    @Test
    void cifrar_noGuardaLaContrasenaEnTextoPlano() {
        String cifrada = cifrador.cifrar("Secreta123");

        assertFalse(cifrada.contains("Secreta123"));
    }

    @Test
    void cifrar_mismaContrasenaDosVeces_generaTextosDistintos() {
        assertNotEquals(cifrador.cifrar("Secreta123"), cifrador.cifrar("Secreta123"));
    }

    @Test
    void coincide_contrasenaCorrecta_regresaTrue() {
        String cifrada = cifrador.cifrar("Secreta123");

        assertTrue(cifrador.coincide("Secreta123", cifrada));
    }

    @Test
    void coincide_contrasenaIncorrecta_regresaFalse() {
        String cifrada = cifrador.cifrar("Secreta123");

        assertFalse(cifrador.coincide("otra", cifrada));
    }

    @Test
    void coincide_textoGuardadoSinFormato_regresaFalse() {
        assertFalse(cifrador.coincide("Secreta123", "texto-invalido"));
    }
}
