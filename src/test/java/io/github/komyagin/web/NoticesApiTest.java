package io.github.komyagin.web;

import com.fasterxml.jackson.databind.DeserializationFeature;
import io.github.komyagin.controller.NoticeController;
import io.github.komyagin.controller.PersonController;
import io.github.komyagin.model.Person;
import io.github.komyagin.support.TestDatabase;
import io.swagger.v3.jaxrs2.integration.resources.OpenApiResource;
import org.glassfish.jersey.jackson.JacksonFeature;
import org.glassfish.jersey.server.ResourceConfig;
import org.glassfish.jersey.test.JerseyTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.ws.rs.client.Entity;
import javax.ws.rs.core.Application;
import javax.ws.rs.core.GenericType;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Прогоняет запросы через настоящий Jersey, а не через прямой вызов методов
 * контроллера: проверяются маршруты, сериализация JSON, валидация тела,
 * обработчики исключений и коды ответов целиком. База — in-memory H2.
 */
class NoticesApiTest extends JerseyTest {

    @Override
    protected Application configure() {
        TestDatabase.start();

        ResourceConfig config = new ResourceConfig();
        // Повторяем состав провайдеров из web.xml: без этого тест проверяет
        // не ту конфигурацию, которая живёт в WAR.
        config.register(new PersonController());
        config.register(new NoticeController());
        config.register(new DataAccessExceptionMapper());
        config.register(new ConstraintViolationExceptionMapper());
        config.register(new WebApplicationExceptionMapper());
        config.register(new UnexpectedExceptionMapper());
        config.register(OpenApiResource.class);
        config.register(JacksonFeature.class);
        config.property(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES.name(), false);
        return config;
    }

    @BeforeEach
    void startApplication() throws Exception {
        setUp();
        TestDatabase.clear();
    }

    @AfterEach
    void stopApplication() throws Exception {
        tearDown();
    }

    private Response createPerson(String body) {
        return target("persons").request()
                .post(Entity.entity(body, MediaType.APPLICATION_JSON));
    }

    private String validPerson(String email) {
        return "{\"firstName\":\"Ivan\",\"lastName\":\"Petrov\",\"email\":\"" + email
                + "\",\"category\":\"INDIVIDUAL\"}";
    }

    @Test
    void emptyDatabaseAnswersEmptyListNotFourOhFour() {
        try (Response response = target("persons").request().get()) {
            assertEquals(200, response.getStatus());
            assertEquals(List.of(), response.readEntity(new GenericType<List<Person>>() { }));
        }
    }

    @Test
    void createReturnsTwoOhOneLocationAndBody() {
        try (Response response = createPerson(validPerson("ivan@example.com"))) {
            assertEquals(201, response.getStatus());
            // Location относительный в коде контроллера, а клиент разворачивает его
            // до абсолютного — важно, что ведёт он именно на созданную запись.
            assertTrue(response.getLocation().toString().endsWith("/persons/1"),
                    "Location: " + response.getLocation());
            assertEquals(1, response.readEntity(Person.class).getId());
        }
    }

    @Test
    void createdPersonIsReadableBack() {
        int id = createPerson(validPerson("ivan@example.com")).readEntity(Person.class).getId();

        try (Response response = target("persons").path(String.valueOf(id)).request().get()) {
            assertEquals(200, response.getStatus());
            assertEquals("ivan@example.com", response.readEntity(Person.class).getEmail());
        }
    }

    @Test
    void unknownPersonIsFourOhFourWithJsonBody() {
        try (Response response = target("persons").path("4242").request().get()) {
            assertEquals(404, response.getStatus());
            assertEquals(MediaType.APPLICATION_JSON_TYPE, response.getMediaType());
            assertEquals("Person with id 4242 does not exist", response.readEntity(ApiError.class).getMessage());
        }
    }

    @Test
    void invalidBodyIsFourOhFourHundredWithFieldDetails() {
        try (Response response = createPerson("{\"firstName\":\"\",\"email\":\"not-an-email\"}")) {
            assertEquals(400, response.getStatus());
            ApiError error = response.readEntity(ApiError.class);
            assertEquals("Invalid request body", error.getMessage());
            assertTrue(error.getDetails().size() >= 3,
                    "должны быть перечислены все нарушенные поля, а было: " + error.getDetails());
        }
    }

    @Test
    void malformedJsonIsFourOhFourHundred() {
        try (Response response = createPerson("{ this is not json")) {
            assertEquals(400, response.getStatus());
        }
    }

    @Test
    void updateReplacesPerson() {
        int id = createPerson(validPerson("ivan@example.com")).readEntity(Person.class).getId();

        try (Response response = target("persons").path(String.valueOf(id)).request()
                .put(Entity.entity(validPerson("new@example.com"), MediaType.APPLICATION_JSON))) {
            assertEquals(200, response.getStatus());
            assertEquals("new@example.com", response.readEntity(Person.class).getEmail());
        }
    }

    @Test
    void deleteIsNoContentAndThenFourOhFour() {
        int id = createPerson(validPerson("ivan@example.com")).readEntity(Person.class).getId();

        try (Response first = target("persons").path(String.valueOf(id)).request().delete()) {
            assertEquals(204, first.getStatus(), "204 No Content не имеет права нести тело");
            assertTrue(first.hasEntity() == false || first.readEntity(String.class).isEmpty(),
                    "тело у 204 должно быть пустым");
        }
        try (Response second = target("persons").path(String.valueOf(id)).request().delete()) {
            assertEquals(404, second.getStatus());
        }
    }

    @Test
    void noticesOfPersonAreListedAndCascadeOnDelete() {
        int personId = createPerson(validPerson("ivan@example.com")).readEntity(Person.class).getId();
        try (Response notice = target("notices").request().post(Entity.entity(
                "{\"personId\":" + personId + ",\"header\":\"Header\",\"body\":\"Body\","
                        + "\"telNumber\":\"+79000000000\",\"category\":\"INDIVIDUAL\"}",
                MediaType.APPLICATION_JSON))) {
            assertEquals(201, notice.getStatus());
            assertNotNull(notice.readEntity(Map.class).get("createdLocalDateTime"),
                    "дату ставит сервер");
        }

        try (Response listed = target("persons").path(personId + "/notices").request().get()) {
            assertEquals(200, listed.getStatus());
            assertEquals(1, listed.readEntity(new GenericType<List<Map<String, Object>>>() { }).size());
        }

        target("persons").path(String.valueOf(personId)).request().delete();

        try (Response afterDelete = target("notices").request().get()) {
            assertEquals(200, afterDelete.getStatus());
            assertEquals(List.of(), afterDelete.readEntity(new GenericType<List<Map<String, Object>>>() { }),
                    "объявления должны уйти вместе с человеком");
        }
    }

    @Test
    void noticesOfUnknownPersonAreFourOhFour() {
        try (Response response = target("persons").path("4242/notices").request().get()) {
            assertEquals(404, response.getStatus());
        }
    }

    @Test
    void openApiSpecificationIsServedAndListsTheResources() {
        try (Response response = target("openapi.json").request().get()) {
            assertEquals(200, response.getStatus());
            String spec = response.readEntity(String.class);
            assertTrue(spec.contains("/persons"), "спецификация должна описывать /persons");
            assertTrue(spec.contains("/notices"), "спецификация должна описывать /notices");
        }
    }
}
