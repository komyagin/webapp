package io.github.komyagin.web;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * Единый формат тела ошибки: клиенту всегда приходит JSON, а не HTML-страница
 * контейнера или кусок stack trace.
 */
@Schema(description = "Error description")
public class ApiError {

    @Schema(description = "What went wrong")
    private final String message;

    @Schema(description = "Per-field details, present for validation errors")
    private final List<String> details;

    public ApiError(String message) {
        this(message, List.of());
    }

    public ApiError(String message, List<String> details) {
        this.message = message;
        this.details = details;
    }

    public String getMessage() {
        return message;
    }

    public List<String> getDetails() {
        return details;
    }
}
