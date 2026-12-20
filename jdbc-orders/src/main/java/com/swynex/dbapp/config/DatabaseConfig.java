package com.swynex.dbapp.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * Loads database connection settings from environment variables, an optional {@code .env} file,
 * or a properties file ({@code config/db.properties}), keeping credentials out of source code.
 *
 * <p>Precedence (highest to lowest):
 * <ol>
 *   <li>Process environment variables ({@code DB_URL}, {@code DB_USER}, {@code DB_PASSWORD})</li>
 *   <li>{@code .env} file in the working directory</li>
 *   <li>Properties file at {@code DB_CONFIG_FILE} / {@code -Ddb.config.file} / {@code config/db.properties}</li>
 * </ol>
 */
public class DatabaseConfig {

    public static final String DEFAULT_PROPERTIES_PATH = "config/db.properties";
    public static final String DEFAULT_ENV_PATH = ".env";
    private static final String PLACEHOLDER_PASSWORD = "your_postgres_password";

    private final String url;
    private final String username;
    private final String password;

    public DatabaseConfig(String url, String username, String password) {
        this.url = requireSetting(url, "db.url / DB_URL");
        this.username = requireSetting(username, "db.username / DB_USER");
        this.password = requirePassword(password);
    }

    public static DatabaseConfig load() {
        String customProps = System.getProperty("db.config.file", System.getenv("DB_CONFIG_FILE"));
        Path propertiesPath = Paths.get(customProps != null && !customProps.isBlank()
                ? customProps
                : DEFAULT_PROPERTIES_PATH);
        return load(Paths.get(DEFAULT_ENV_PATH), propertiesPath, System.getenv());
    }

    static DatabaseConfig load(Path envPath, Path propertiesPath, Map<String, String> envVars) {
        Properties fileProps = loadPropertiesFile(propertiesPath);
        Map<String, String> dotEnv = loadDotEnv(envPath);

        String url = firstNonBlank(
                envVars.get("DB_URL"),
                dotEnv.get("DB_URL"),
                fileProps.getProperty("db.url")
        );
        String username = firstNonBlank(
                envVars.get("DB_USER"),
                dotEnv.get("DB_USER"),
                fileProps.getProperty("db.username")
        );
        String password = firstNonBlank(
                envVars.get("DB_PASSWORD"),
                dotEnv.get("DB_PASSWORD"),
                fileProps.getProperty("db.password")
        );

        return new DatabaseConfig(url, username, password);
    }

    private static Properties loadPropertiesFile(Path path) {
        Properties props = new Properties();
        if (path != null && Files.isRegularFile(path)) {
            try (InputStream in = Files.newInputStream(path)) {
                props.load(in);
            } catch (IOException ex) {
                throw new IllegalStateException("Failed to read database properties file: " + path, ex);
            }
        }
        return props;
    }

    private static Map<String, String> loadDotEnv(Path path) {
        Map<String, String> values = new HashMap<>();
        if (path == null || !Files.isRegularFile(path)) {
            return values;
        }
        try {
            List<String> lines = Files.readAllLines(path);
            for (String rawLine : lines) {
                String line = rawLine.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                int eqIdx = line.indexOf('=');
                if (eqIdx <= 0) {
                    continue;
                }
                String key = line.substring(0, eqIdx).trim();
                String val = line.substring(eqIdx + 1).trim();
                if ((val.startsWith("\"") && val.endsWith("\""))
                        || (val.startsWith("'") && val.endsWith("'"))) {
                    if (val.length() >= 2) {
                        val = val.substring(1, val.length() - 1);
                    }
                }
                values.put(key, val);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to read .env file: " + path, ex);
        }
        return values;
    }

    private static String firstNonBlank(String... candidates) {
        for (String c : candidates) {
            if (c != null && !c.isBlank()) {
                return c.trim();
            }
        }
        return null;
    }

    private static String requireSetting(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Missing database configuration for '" + name + "'. "
                            + "Set DB_URL, DB_USER, and DB_PASSWORD environment variables, "
                            + "create a .env file from .env.example, "
                            + "or copy config/db.properties.example to config/db.properties.");
        }
        return value.trim();
    }

    private static String requirePassword(String password) {
        if (password == null || password.isBlank() || PLACEHOLDER_PASSWORD.equals(password.trim())) {
            throw new IllegalStateException(
                    "Missing or placeholder database password. "
                            + "Configure DB_PASSWORD (env var or .env) or db.password in config/db.properties.");
        }
        return password;
    }

    public String getUrl() {
        return url;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }
}
