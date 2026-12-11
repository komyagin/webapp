package io.github.komyagin.dao;

import io.github.komyagin.model.Category;
import io.github.komyagin.support.TestDatabase;
import io.github.komyagin.model.Notice;
import io.github.komyagin.model.Person;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NoticeSqlRepositoryTest {

    private final PersonSqlRepository people = new PersonSqlRepository();
    private final NoticeSqlRepository notices = new NoticeSqlRepository();

    @BeforeAll
    static void startDatabase() {
        TestDatabase.start();
    }

    @BeforeEach
    void clear() {
        TestDatabase.clear();
    }

    private int newPerson(String email) {
        return people.create(new Person("Ivan", "Petrov", email, Category.INDIVIDUAL)).getId();
    }

    private Notice newNotice(int personId) {
        return notices.create(new Notice(0, personId, "Header", "Body", "+79000000000",
                null, null, Category.INDIVIDUAL));
    }

    @Test
    void createAssignsIdAndServerSideTimestamps() {
        Notice created = newNotice(newPerson("ivan@example.com"));

        assertTrue(created.getId() > 0);
        assertNotNull(created.getCreatedLocalDateTime(), "дату создания ставит сервер, а не клиент");
        assertNotNull(created.getUpdatedLocalDateTime());
    }

    @Test
    void findByIdIsEmptyForUnknownId() {
        assertTrue(notices.findById(4242).isEmpty());
    }

    @Test
    void findByPersonIdReturnsOnlyThatPersonsNotices() {
        int first = newPerson("first@example.com");
        int second = newPerson("second@example.com");
        newNotice(first);
        newNotice(first);
        newNotice(second);

        assertEquals(2, notices.findByPersonId(first).size());
        assertEquals(1, notices.findByPersonId(second).size());
        assertTrue(notices.findByPersonId(999).isEmpty());
    }

    @Test
    void updateKeepsCreationDateAndRefreshesUpdateDate() {
        Notice created = newNotice(newPerson("ivan@example.com"));
        created.setHeader("Changed");

        assertTrue(notices.update(created));

        Notice stored = notices.findById(created.getId()).orElseThrow();
        assertEquals("Changed", stored.getHeader());
        assertEquals(created.getCreatedLocalDateTime(), stored.getCreatedLocalDateTime());
        // Регрессия на усечение: без него на Linux значение после round-trip
        // теряет наносекунды и сравнение выше распадается.
        assertEquals(0, stored.getCreatedLocalDateTime().getNano() % 1000,
                "в базе микросекунды, наносекунд быть не должно");
    }

    @Test
    void updateIsFalseForUnknownNotice() {
        Notice ghost = newNotice(newPerson("ivan@example.com"));
        ghost.setId(9999);

        assertFalse(notices.update(ghost));
    }

    @Test
    void deleteRemovesNoticeAndIsFalseWhenAbsent() {
        Notice created = newNotice(newPerson("ivan@example.com"));

        assertTrue(notices.delete(created.getId()));
        assertFalse(notices.delete(created.getId()));
    }

    @Test
    void deletingPersonRemovesTheirNotices() {
        // Именно из-за отсутствия каскада удаление человека с объявлениями
        // падало на внешнем ключе.
        int person = newPerson("ivan@example.com");
        newNotice(person);
        newNotice(person);

        assertTrue(people.delete(person));
        assertTrue(notices.findByPersonId(person).isEmpty());
        assertEquals(0, notices.findAll().size());
    }

    @Test
    void findAllReturnsEveryNotice() {
        int person = newPerson("ivan@example.com");
        newNotice(person);
        newNotice(person);

        List<Notice> all = notices.findAll();
        assertEquals(2, all.size());
        assertEquals("Header", all.get(0).getHeader());
    }
}
