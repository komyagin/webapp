package io.github.komyagin.web;

import io.github.komyagin.util.DataAccessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

/**
 * Сбой базы — это 503, а не 404. Раньше репозитории глотали {@code SQLException}
 * и возвращали {@code null} или пустой список, поэтому мёртвая база выглядела
 * для клиента как «запись не найдена».
 */
@Provider
public class DataAccessExceptionMapper implements ExceptionMapper<DataAccessException> {

    private static final Logger logger = LoggerFactory.getLogger(DataAccessExceptionMapper.class);

    @Override
    public Response toResponse(DataAccessException exception) {
        logger.error("Database failure: {}", exception.getMessage(), exception);
        return Response.status(Response.Status.SERVICE_UNAVAILABLE)
                .entity(new ApiError("The database is currently unavailable"))
                .build();
    }
}
