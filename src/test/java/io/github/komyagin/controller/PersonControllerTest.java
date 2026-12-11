package io.github.komyagin.controller;

import io.github.komyagin.model.Category;
import io.github.komyagin.model.Notice;
import io.github.komyagin.model.Person;
import io.github.komyagin.service.PersonService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.ws.rs.NotFoundException;
import javax.ws.rs.core.Response;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Проверяет контракт контроллера: коды ответов и тело. База подменена памятью,
 * поэтому тест не зависит от PostgreSQL.
 */
class PersonControllerTest {

    private FakeRepositories.People people;
    private FakeRepositories.Notices notices;
    private PersonController controller;

    @BeforeEach
    void setUp() {
        people = new FakeRepositories.People();
        notices = new FakeRepositories.Notices();
        controller = new PersonController(new PersonService(people, notices));
    }

    private Person newPerson() {
        Response response = controller.create(
                new Person("Ivan", "Petrov", "ivan@example.com", Category.INDIVIDUAL));
        return (Person) response.getEntity();
    }

    @Test
    void listIsTwentyHundredEvenWhenEmpty() {
        assertEquals(List.of(), controller.list(), "пустой список — это успешный ответ, а не 404");
    }

    @Test
    void getReturnsExistingPerson() {
        Person created = newPerson();

        assertEquals(created.getId(), controller.get(created.getId()).getId());
    }

    @Test
    void getUnknownPersonIsNotFound() {
        assertThrows(NotFoundException.class, () -> controller.get(4242));
    }

    @Test
    void createReturnsTwoOhOneWithLocation() {
        Response response = controller.create(
                new Person("Ivan", "Petrov", "ivan@example.com", Category.INDIVIDUAL));

        assertEquals(201, response.getStatus());
        assertNotNull(response.getLocation(), "созданная запись должна быть доступна по Location");
        assertEquals("persons/1", response.getLocation().toString());
        assertEquals(1, ((Person) response.getEntity()).getId());
    }

    @Test
    void updateReplacesPersonAndReturnsIt() {
        Person created = newPerson();
        created.setLastName("Sidorov");

        Person updated = controller.update(created.getId(), created);

        assertEquals("Sidorov", updated.getLastName());
        assertEquals("Sidorov", people.findById(created.getId()).orElseThrow().getLastName());
    }

    @Test
    void updateOfUnknownPersonIsNotFound() {
        assertThrows(NotFoundException.class,
                () -> controller.update(4242, new Person(4242, "Ivan", "Petrov", "ivan@example.com",
                        Category.INDIVIDUAL)));
    }

    @Test
    void updateIgnoresIdFromBodyAndUsesAddress() {
        Person created = newPerson();
        // Тело пытается переписать другую запись — идентификатор из адреса важнее.
        created.setId(9999);

        assertThrows(NotFoundException.class, () -> controller.update(4242, created));
    }

    @Test
    void deleteReturnsNoContentThenNotFound() {
        Person created = newPerson();

        assertEquals(204, controller.delete(created.getId()).getStatus());
        assertThrows(NotFoundException.class, () -> controller.delete(created.getId()));
    }

    @Test
    void deleteOfUnknownPersonIsNotFound() {
        assertThrows(NotFoundException.class, () -> controller.delete(4242));
    }

    @Test
    void noticesOfKnownPersonWithoutNoticesAreAnEmptyList() {
        Person created = newPerson();

        assertTrue(controller.notices(created.getId()).isEmpty());
    }

    @Test
    void noticesOfUnknownPersonAreNotFound() {
        assertThrows(NotFoundException.class, () -> controller.notices(4242));
    }

    @Test
    void noticesReturnsOnlyThoseOfThePerson() {
        Person first = newPerson();
        Person second = newPerson();
        notices.stored.add(new Notice(1, first.getId(), "Header", "Body", "+79000000000",
                null, null, Category.INDIVIDUAL));

        List<Notice> result = controller.notices(first.getId());

        assertEquals(1, result.size());
        assertTrue(controller.notices(second.getId()).isEmpty());
    }
}
