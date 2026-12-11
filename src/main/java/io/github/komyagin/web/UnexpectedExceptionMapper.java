package io.github.komyagin.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

/**
 * Последняя линия обороны: любое непредвиденное исключение превращается в 500
 * с коротким сообщением. Stack trace уходит в лог, а не клиенту.
 */
@Provider
public class UnexpectedExceptionMapper implements ExceptionMapper<Exception> {

    private static final Logger logger = LoggerFactory.getLogger(UnexpectedExceptionMapper.class);

    @Override
    public Response toResponse(Exception exception) {
        logger.error("Unexpected failure while serving a request", exception);
        return Response.serverError()
                .entity(new ApiError("The request could not be completed"))
                .build();
    }
}
