package io.github.komyagin.util;

/**
 * Поднялась ошибка на уровне базы данных.
 *
 * <p>Существенно, что это отдельный тип, а не {@code false} или {@code null}:
 * «в базе нет такой записи» и «база недоступна» — разные ситуации, и отвечать
 * на них надо по-разному (404 против 503).
 */
public class DataAccessException extends RuntimeException {

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }

    public DataAccessException(String message) {
        super(message);
    }
}
