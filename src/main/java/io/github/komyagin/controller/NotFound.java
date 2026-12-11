package io.github.komyagin.controller;

import javax.ws.rs.NotFoundException;
import javax.ws.rs.core.Response;

/**
 * Единый способ поднять «нет такой сущности», чтобы текст ответа всегда
 * совпадал со статусом: {@link NotFoundException} даёт 404.
 */
final class NotFound {

    private NotFound() {
    }

    static NotFoundException forEntity(String entity, int id) {
        return new NotFoundException(entity + " with id " + id + " does not exist",
                Response.status(Response.Status.NOT_FOUND).build());
    }
}
