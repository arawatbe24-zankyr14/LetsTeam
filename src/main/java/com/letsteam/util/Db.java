package com.letsteam.util;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Small JDBC helper used by every DAO.
 *
 * <p>It reads {@code db.properties} from the classpath once, loads the JDBC
 * driver and hands out connections. Connections are always closed by the
 * caller with try-with-resources, so no connection is leaked.</p>
 *
 * <p>Configuration can be overridden with the environment variables
 * {@code LETSTEAM_DB_URL}, {@code LETSTEAM_DB_USER} and
 * {@code LETSTEAM_DB_PASSWORD} without rebuilding the WAR.</p>
 */
public final class Db {

    private static final String CONFIG_FILE = "db.properties";

    private static final String URL;
    private static final String USER;
    private static final String PASSWORD;

    static {
        Properties properties = new Properties();
        try (InputStream in = Db.class.getClassLoader().getResourceAsStream(CONFIG_FILE)) {
            if (in == null) {
                throw new IllegalStateException("Configuration file " + CONFIG_FILE + " was not found on the classpath");
            }
            properties.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Could not read " + CONFIG_FILE, e);
        }

        URL = firstNonBlank(System.getenv("LETSTEAM_DB_URL"), properties.getProperty("db.url"));
        USER = firstNonBlank(System.getenv("LETSTEAM_DB_USER"), properties.getProperty("db.user"));
        PASSWORD = firstNonBlank(System.getenv("LETSTEAM_DB_PASSWORD"), properties.getProperty("db.password"));

        String driver = properties.getProperty("db.driver", "com.mysql.cj.jdbc.Driver");
        try {
            Class.forName(driver);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("JDBC driver not found on the classpath: " + driver, e);
        }
    }

    private Db() {
        // utility class
    }

    /**
     * Opens a new database connection. Always use try-with-resources:
     * <pre>
     * try (Connection c = Db.getConnection();
     *      PreparedStatement ps = c.prepareStatement(sql)) { ... }
     * </pre>
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    /** Returns the JDBC URL currently in use (useful for the status page). */
    public static String getUrl() {
        return URL;
    }

    private static String firstNonBlank(String first, String second) {
        if (first != null && !first.isBlank()) {
            return first.trim();
        }
        return second == null ? null : second.trim();
    }
}
