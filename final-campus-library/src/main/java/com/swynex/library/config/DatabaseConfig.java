package com.swynex.library.config;

import com.swynex.library.exception.DatabaseException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Externalized database configuration provider reading {@code DB_URL}, {@code DB_USER},
 * and {@code DB_PASSWORD} from environment variables or a local {@code .env} file.
 */
public final class DatabaseConfig {

    private static final String ENV_DB_URL = "DB_URL";
    private static final String ENV_DB_USER = "DB_USER";
    private static final String ENV_DB_PASSWORD = "DB_PASSWORD";

    private final String url;
    private final String user;
    private final String password;

    public DatabaseConfig(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    /**
     * Loads credentials from system environment variables first, falling back to {@code .env}.
     */
    public static DatabaseConfig load() throws DatabaseException {
        Map<String, String> dotEnv = loadDotEnv(Paths.get(".env"));
        String url = resolveSetting(ENV_DB_URL, dotEnv);
        String user = resolveSetting(ENV_DB_USER, dotEnv);
        String password = resolveSetting(ENV_DB_PASSWORD, dotEnv);

        if (isBlank(url) || isBlank(user) || password == null) {
            throw new DatabaseException(
                    "[DATABASE ERROR] Missing database credentials. Set DB_URL, DB_USER, and DB_PASSWORD "
                            + "as environment variables or copy .env.example to .env.");
        }
        return new DatabaseConfig(url.trim(), user.trim(), password);
    }

    public Connection getConnection() throws DatabaseException {
        try {
            return DriverManager.getConnection(url, user, password);
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("Database connection", ex);
        }
    }

    public String getUrl() {
        return url;
    }

    public String getUser() {
        return user;
    }

    private static String resolveSetting(String key, Map<String, String> dotEnv) {
        String envValue = System.getenv(key);
        if (envValue != null && !envValue.isBlank()) {
            return envValue;
        }
        return dotEnv.get(key);
    }

    static Map<String, String> loadDotEnv(Path envPath) throws DatabaseException {
        Map<String, String> values = new HashMap<>();
        if (!Files.exists(envPath)) {
            return values;
        }
        try {
            List<String> lines = Files.readAllLines(envPath, StandardCharsets.UTF_8);
            for (String rawLine : lines) {
                String line = rawLine.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                int eqIndex = line.indexOf('=');
                if (eqIndex <= 0) {
                    continue;
                }
                String key = line.substring(0, eqIndex).trim();
                String val = stripSurroundingQuotes(line.substring(eqIndex + 1).trim());
                values.put(key, val);
            }
            return values;
        } catch (IOException ex) {
            throw new DatabaseException("[DATABASE ERROR] Failed to read .env file: " + ex.getMessage(), null, ex);
        }
    }

    private static String stripSurroundingQuotes(String value) {
        if (value.length() >= 2) {
            if ((value.startsWith("\"") && value.endsWith("\""))
                    || (value.startsWith("'") && value.endsWith("'"))) {
                return value.substring(1, value.length() - 1);
            }
        }
        return value;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
