package conexion;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Obtiene conexiones usando exclusivamente configuración local externa al WAR. */
public final class Conexion {

    private static final Logger LOGGER = Logger.getLogger(Conexion.class.getName());
    private static final Path ARCHIVO_CONFIG = Path.of(
            System.getProperty("user.home"), ".config", "donlicor", "database.properties");

    public Conexion() { }

    public static Connection getConexion() {
        Properties config = new Properties();
        if (!Files.isRegularFile(ARCHIVO_CONFIG)) {
            LOGGER.severe("No existe la configuración local de base de datos: " + ARCHIVO_CONFIG);
            return null;
        }

        try (InputStream entrada = Files.newInputStream(ARCHIVO_CONFIG)) {
            config.load(entrada);
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "No se pudo leer la configuración local de base de datos.", e);
            return null;
        }

        String url = config.getProperty("url");
        String user = config.getProperty("user");
        String password = config.getProperty("password");
        if (blank(url) || blank(user) || password == null) {
            LOGGER.severe("La configuración local requiere url, user y password.");
            return null;
        }

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            return DriverManager.getConnection(url.trim(), user.trim(), password);
        } catch (ClassNotFoundException e) {
            LOGGER.log(Level.SEVERE, "No está disponible MySQL Connector/J.", e);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo conectar a la base de datos (SQLState {0}, código {1}).",
                    new Object[]{e.getSQLState(), e.getErrorCode()});
        }
        return null;
    }

    public Connection conectar() {
        return getConexion();
    }

    public static void cerrarConexion(Connection con) {
        if (con != null) {
            try {
                con.close();
            } catch (SQLException e) {
                LOGGER.log(Level.WARNING, "No se pudo cerrar la conexión JDBC.", e);
            }
        }
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }
}
