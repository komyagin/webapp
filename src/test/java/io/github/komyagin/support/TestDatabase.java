package io.github.komyagin.support;

import io.github.komyagin.util.ConnectionFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Поднимает in-memory H2 и переключает на неё {@code ConnectionFactory},
 * чтобы тесты слоя доступа к данным не требовали PostgreSQL.
 *
 * <p>Свойства JVM ставятся выше переменных окружения именно ради этого:
 * тест не зависит от того, что настроено на машине разработчика.
 */
public final class TestDatabase {

    private static boolean started;

    private TestDatabase() {
    }

    public static synchronized void start() {
        if (started) {
            return;
        }
        System.setProperty("db.url", "jdbc:h2:mem:webapp;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE");
        System.setProperty("db.user", "sa");
        System.setProperty("db.driver", "org.h2.Driver");

        try (Connection connection = ConnectionFactory.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("DROP SCHEMA IF EXISTS lab CASCADE");
            for (String sql : schema().split(";")) {
                if (!sql.isBlank()) {
                    statement.execute(sql.trim());
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось инициализировать тестовую базу", e);
        }
        started = true;
    }

    /**
     * Пересоздаёт схему: каждый тест стартует с пустых таблиц и счётчиков
     * идентификаторов, поэтому тесты не зависят от порядка запуска.
     */
    public static void clear() {
        try (Connection connection = ConnectionFactory.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("DROP SCHEMA IF EXISTS lab CASCADE");
            for (String sql : schema().split(";")) {
                if (!sql.isBlank()) {
                    statement.execute(sql.trim());
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось пересоздать тестовую схему", e);
        }
    }

    private static String schema() {
        try (InputStream input = TestDatabase.class.getClassLoader().getResourceAsStream("schema-h2.sql")) {
            if (input == null) {
                throw new IllegalStateException("schema-h2.sql не найден в classpath");
            }
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
