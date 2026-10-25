package pe.edu.utp.dentrix.util;

import org.mindrot.jbcrypt.BCrypt;

/**
 * Utilidades de hash y verificacion de contrasenas con BCrypt.
 * <p>
 * Se usa en el alta de usuarios y en la autenticacion. La contrasena nunca se
 * almacena en texto plano: se guarda el hash con sal incorporada y coste 10, y
 * la comparacion se delega en BCrypt para evitar comparaciones directas.
 */
public final class PasswordUtil {

    private static final int COSTE = 10;

    private PasswordUtil() {
    }

    /**
     * Genera el hash BCrypt de una contrasena en texto plano.
     * <p>
     * Cada llamada produce una sal nueva, por lo que dos hashes de la misma
     * contrasena seran distintos.
     *
     * @param clave contrasena en texto plano
     * @return hash BCrypt listo para almacenar
     */
    public static String hash(String clave) {
        return BCrypt.hashpw(clave, BCrypt.gensalt(COSTE));
    }

    /**
     * Comprueba si una contrasena en texto plano corresponde al hash almacenado.
     *
     * @param clave contrasena ingresada por el usuario
     * @param hash hash BCrypt guardado en la base de datos
     * @return {@code true} si coinciden; {@code false} si no coinciden o hay nulos
     */
    public static boolean verificar(String clave, String hash) {
        if (clave == null || hash == null) {
            return false;
        }
        return BCrypt.checkpw(clave, hash);
    }
}
