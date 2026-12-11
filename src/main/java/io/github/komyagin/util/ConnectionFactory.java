package io.github.komyagin.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Даёт соединения к PostgreSQL.
 *
 * <p>Значения настроек берутся, в порядке приоритета, из переменной окружения,
 * из системного свойства JVM и из {@code config.properties} в classpath. Это нужно
 * для того, чтобы один и тот же WAR можно было запустить против разных баз,
 * не пересобирая его и не храня боевые пароли в репозитории.
 */
public final class ConnectionFactory {

    private static final Logger logger = LoggerFactory.getLogger(ConnectionFactory.class);

    private static final String CONFIG_FILE = "config.properties";

    private static final Properties FILE_PROPERTIES = loadFileProperties();

    private ConnectionFactory() {
    }

    /**
     * @return открытое соединение; вызывающий обязан закрыть его
     * @throws DataAccessException если соединение открыть не удалось
     */
    public static Connection getConnection() {
        String url = setting("db.url", "DB_URL", "jdbc:postgresql://localhost/postgres?currentSchema=lab");
        String user = setting("db.user", "DB_USER", "postgres");
        String password = setting("db.password", "DB_PASSWORD", "");
        String driver = setting("db.driver", "DB_DRIVER", "org.postgresql.Driver");

        try {
            Class.forName(driver);
        } catch (ClassNotFoundException e) {
            throw new DataAccessException("Драйвер " + driver + " не найден в classpath", e);
        }

        try {
            Connection connection = DriverManager.getConnection(url, user, password);
            logger.debug("Connected to {}", url);
            return connection;
        } catch (SQLException e) {
            throw new DataAccessException("Не удалось подключиться к базе " + url + ": " + e.getMessage(), e);
        }
    }

    private static Properties loadFileProperties() {
        Properties properties = new Properties();
        try (InputStream input = ConnectionFactory.class.getClassLoader().getResourceAsStream(CONFIG_FILE)) {
            if (input == null) {
                logger.warn("{} не найден в classpath — используются переменные окружения и значения по умолчанию",
                        CONFIG_FILE);
                return properties;
            }
            properties.load(input);
        } catch (IOException e) {
            logger.warn("Не удалось прочитать {} — используются переменные окружения и значения по умолчанию",
                    CONFIG_FILE, e);
        }
        return properties;
    }

    /**
     * @param property   ключ в config.properties
     * @param environment имя переменной окружения, которой можно переопределить свойство
     * @param fallback    значение, если нигде не задано
     */
    private static String setting(String property, String environment, String fallback) {
        // Свойство JVM стоит выше переменной окружения: его передают явно при запуске
        // конкретного процесса, а окружение у процесса может быть общим.
        String fromSystem = System.getProperty(property);
        if (isSet(fromSystem)) {
            return fromSystem;
        }
        String fromEnvironment = System.getenv(environment);
        if (isSet(fromEnvironment)) {
            return fromEnvironment;
        }
        String fromFile = FILE_PROPERTIES.getProperty(property);
        return isSet(fromFile) ? fromFile : fallback;
    }

    private static boolean isSet(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
