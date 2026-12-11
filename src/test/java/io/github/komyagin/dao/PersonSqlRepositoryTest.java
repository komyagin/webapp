package io.github.komyagin.dao;

import io.github.komyagin.model.Category;
import io.github.komyagin.support.TestDatabase;
import io.github.komyagin.model.Person;
import io.github.komyagin.util.DataAccessException;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PersonSqlRepositoryTest {

    private final PersonSqlRepository repository = new PersonSqlRepository();

    @BeforeAll
    static void startDatabase() {
        TestDatabase.start();
    }

    @BeforeEach
    void clear() {
        TestDatabase.clear();
    }

    @Test
    void createAssignsGeneratedId() {
        Person created = repository.create(new Person("Ivan", "Petrov", "ivan@example.com", Category.INDIVIDUAL));

        assertTrue(created.getId() > 0, "база должна вернуть идентификатор");
        Person stored = repository.findById(created.getId()).orElseThrow();
        assertEquals("Ivan", stored.getFirstName());
        assertEquals("ivan@example.com", stored.getEmail());
        assertEquals(Category.INDIVIDUAL, stored.getCategory());
    }

    @Test
    void findByIdIsEmptyForUnknownId() {
        assertTrue(repository.findById(4242).isEmpty());
    }

    @Test
    void findAllReturnsEverything() {
        repository.create(new Person("Ivan", "Petrov", "ivan@example.com", Category.INDIVIDUAL));
        repository.create(new Person("Olga", "Ivanova", "olga@example.com", Category.COMPANY));

        assertEquals(2, repository.findAll().size());
    }

    @Test
    void findAllIsEmptyWhenThereIsNothing() {
        assertTrue(repository.findAll().isEmpty(), "пустая база — это пустой список, а не ошибка");
    }

    @Test
    void updateChangesExistingPerson() {
        Person created = repository.create(new Person("Ivan", "Petrov", "ivan@example.com", Category.INDIVIDUAL));
        created.setLastName("Sidorov");

        assertTrue(repository.update(created));
        assertEquals("Sidorov", repository.findById(created.getId()).orElseThrow().getLastName());
    }

    @Test
    void updateIsFalseForUnknownPerson() {
        assertFalse(repository.update(new Person(999, "Ivan", "Petrov", "ivan@example.com", Category.INDIVIDUAL)));
    }

    @Test
    void deleteRemovesPersonAndIsFalseWhenAbsent() {
        Person created = repository.create(new Person("Ivan", "Petrov", "ivan@example.com", Category.INDIVIDUAL));

        assertTrue(repository.delete(created.getId()));
        assertFalse(repository.delete(created.getId()));
    }

    @Test
    void categoryIsReadRegardlessOfCaseStoredInDatabase() {
        // В исторических данных категория встречалась в нижнем регистре, и
        // Category.valueOf на этом падал.
        repository.create(new Person("Ivan", "Petrov", "ivan@example.com", Category.INDIVIDUAL));
        try (java.sql.Connection connection = io.github.komyagin.util.ConnectionFactory.getConnection();
             java.sql.Statement statement = connection.createStatement()) {
            statement.executeUpdate("UPDATE lab.person SET category = 'company'");
        } catch (java.sql.SQLException e) {
            throw new IllegalStateException(e);
        }

        assertEquals(Category.COMPANY, repository.findAll().get(0).getCategory());
    }

    @Test
    void duplicateEmailIsReportedAsDataAccessFailure() {
        repository.create(new Person("Ivan", "Petrov", "ivan@example.com", Category.INDIVIDUAL));

        assertThrows(DataAccessException.class,
                () -> repository.create(new Person("Igor", "Smit", "ivan@example.com", Category.INDIVIDUAL)),
                "нарушение UNIQUE должно быть видно как сбой базы, а не как «не удалось»");
    }

    @Test
    void listIsOrderedAndCompleteAfterSeveralInserts() {
        for (int i = 0; i < 5; i++) {
            repository.create(new Person("Name" + i, "Last" + i, "user" + i + "@example.com", Category.INDIVIDUAL));
        }

        List<Person> people = repository.findAll();
        assertEquals(5, people.size());
        assertEquals("user0@example.com", people.get(0).getEmail());
        assertEquals("user4@example.com", people.get(4).getEmail());
    }
}
