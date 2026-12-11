package io.github.komyagin.web;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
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

    /**
     * Конструктор помечен {@link JsonCreator}, чтобы класс был не только сериализуем
     * (как ответ), но и разбираем обратно: без него Jackson не может прочитать
     * ошибку на клиенте, где есть только этот конструктор с аргументами.
     */
    @JsonCreator
    public ApiError(@JsonProperty("message") String message,
                    @JsonProperty("details") List<String> details) {
        this.message = message;
        this.details = details == null ? List.of() : details;
    }

    public String getMessage() {
        return message;
    }

    public List<String> getDetails() {
        return details;
    }
}
