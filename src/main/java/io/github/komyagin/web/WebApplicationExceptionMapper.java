package io.github.komyagin.web;

import javax.ws.rs.WebApplicationException;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

/**
 * Сохраняет статус и текст исключений, которые контроллеры поднимают сами
 * (например {@code NotFoundException}), и не даёт контейнеру подставить
 * собственную HTML-страницу.
 */
@Provider
public class WebApplicationExceptionMapper implements ExceptionMapper<WebApplicationException> {

    @Override
    public Response toResponse(WebApplicationException exception) {
        Response original = exception.getResponse();
        String message = exception.getMessage() == null ? original.getStatusInfo().getReasonPhrase()
                : exception.getMessage();
        return Response.status(original.getStatus())
                .entity(new ApiError(message))
                .build();
    }
}
