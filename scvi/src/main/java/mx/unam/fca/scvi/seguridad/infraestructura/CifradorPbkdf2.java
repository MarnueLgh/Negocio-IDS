package mx.unam.fca.scvi.seguridad.infraestructura;

import mx.unam.fca.scvi.seguridad.dominio.CifradorContrasena;
import org.springframework.stereotype.Component;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Implementación de CifradorContrasena con PBKDF2, que ya viene incluido en
 * Java, para no agregar dependencias nuevas al pom.xml compartido.
 * Responsabilidad principal: generar una sal aleatoria por contraseña y
 * guardar ambas en un solo texto con el formato "sal:hash" en Base64.
 *
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@Component
public class CifradorPbkdf2 implements CifradorContrasena {

    private static final String ALGORITMO = "PBKDF2WithHmacSHA256";
    private static final int ITERACIONES = 65_536;
    private static final int LONGITUD_LLAVE = 256;
    private static final int LONGITUD_SAL = 16;
    private static final String SEPARADOR = ":";

    private final SecureRandom generadorAleatorio = new SecureRandom();

    /**
     * {@inheritDoc}
     *
     * @author González de Santiago Zurisadai Equipo 1
     */
    @Override
    public String cifrar(String contrasena) {
        byte[] sal = new byte[LONGITUD_SAL];
        generadorAleatorio.nextBytes(sal);
        byte[] hash = calcularHash(contrasena, sal);
        Base64.Encoder codificador = Base64.getEncoder();
        return codificador.encodeToString(sal) + SEPARADOR + codificador.encodeToString(hash);
    }

    /**
     * {@inheritDoc}
     * Si el texto guardado no tiene el formato esperado se considera que no
     * coincide, en lugar de lanzar un error.
     *
     * @author González de Santiago Zurisadai Equipo 1
     */
    @Override
    public boolean coincide(String contrasena, String contrasenaCifrada) {
        if (contrasena == null || contrasenaCifrada == null || !contrasenaCifrada.contains(SEPARADOR)) {
            return false;
        }
        String[] partes = contrasenaCifrada.split(SEPARADOR);
        try {
            byte[] sal = Base64.getDecoder().decode(partes[0]);
            byte[] hashGuardado = Base64.getDecoder().decode(partes[1]);
            byte[] hashCalculado = calcularHash(contrasena, sal);
            return MessageDigest.isEqual(hashGuardado, hashCalculado);
        } catch (IllegalArgumentException excepcion) {
            return false;
        }
    }

    private byte[] calcularHash(String contrasena, byte[] sal) {
        PBEKeySpec especificacion = new PBEKeySpec(contrasena.toCharArray(), sal, ITERACIONES, LONGITUD_LLAVE);
        try {
            return SecretKeyFactory.getInstance(ALGORITMO).generateSecret(especificacion).getEncoded();
        } catch (GeneralSecurityException excepcion) {
            throw new IllegalStateException("El algoritmo " + ALGORITMO + " no está disponible", excepcion);
        } finally {
            especificacion.clearPassword();
        }
    }
}
