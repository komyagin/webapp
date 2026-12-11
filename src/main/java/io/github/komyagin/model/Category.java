package io.github.komyagin.model;

import java.util.Locale;

public enum Category {
    INDIVIDUAL,
    COMPANY;

    /**
     * Читает категорию из колонки БД. Колонка исторически допускает {@code NULL}
     * и разный регистр (в тестовых данных встречается {@code company}), а
     * {@code valueOf} на этом падает с {@link NullPointerException} или
     * {@link IllegalArgumentException}, что превращалось в 500 на ровном месте.
     *
     * @return {@code null}, если значение пустое; иначе категорию
     * @throws IllegalArgumentException если значение не похоже ни на одну категорию
     */
    public static Category from(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return valueOf(value.trim().toUpperCase(Locale.ROOT));
    }
}
