package seguridad;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Hash PBKDF2 para nuevas contraseñas y verificación temporal de valores legados. */
public final class PasswordUtil {

    private static final String PREFIX = "p2$";
    private static final int ITERATIONS = 210_000;
    private static final int SALT_BYTES = 16;
    private static final int KEY_BITS = 128;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordUtil() { }

    public static String hash(String password) {
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("La contraseña es obligatoria.");
        }
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        byte[] key = derive(password.toCharArray(), salt);
        String encoded = PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(salt)
                + Base64.getUrlEncoder().withoutPadding().encodeToString(key);
        if (encoded.length() > 50) {
            throw new IllegalStateException("El hash no cabe en el campo actual de usuarios.clave.");
        }
        return encoded;
    }

    /** Los valores legados se comparan sin modificarlos; nuevas claves usan PBKDF2. */
    public static boolean verificar(String almacenada, String candidata) {
        if (almacenada == null || candidata == null) return false;
        if (!almacenada.startsWith(PREFIX)) {
            return MessageDigest.isEqual(
                    almacenada.getBytes(StandardCharsets.UTF_8),
                    candidata.getBytes(StandardCharsets.UTF_8));
        }
        try {
            String payload = almacenada.substring(PREFIX.length());
            if (payload.length() != 44) return false;
            byte[] salt = Base64.getUrlDecoder().decode(payload.substring(0, 22));
            byte[] esperado = Base64.getUrlDecoder().decode(payload.substring(22));
            byte[] calculado = derive(candidata.toCharArray(), salt);
            return MessageDigest.isEqual(esperado, calculado);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static byte[] derive(char[] password, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, KEY_BITS);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo procesar la contraseña.", e);
        } finally {
            spec.clearPassword();
            java.util.Arrays.fill(password, '\0');
        }
    }
}
