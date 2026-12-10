package mx.unam.fca.scvi.seguridad.dominio;

/**
 * Estrategia para cifrar y verificar contraseñas.
 * Responsabilidad principal: separar el algoritmo de cifrado del servicio de
 * usuarios. Se aplica el patrón Strategy (Unidad 4): si más adelante se decide
 * usar otro algoritmo, solo se agrega una implementación nueva y
 * UsuarioServicio no cambia.
 *
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
public interface CifradorContrasena {

    /**
     * Cifra una contraseña en texto plano.
     *
     * @param contrasena contraseña escrita por el usuario.
     * @return texto cifrado que se guarda en la base de datos.
     */
    String cifrar(String contrasena);

    /**
     * Compara una contraseña en texto plano contra la guardada.
     *
     * @param contrasena        contraseña escrita por el usuario.
     * @param contrasenaCifrada valor guardado en la base de datos.
     * @return true si coinciden.
     */
    boolean coincide(String contrasena, String contrasenaCifrada);
}
