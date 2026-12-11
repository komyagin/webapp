package io.github.komyagin.service;

import io.github.komyagin.dao.NoticeRepository;
import io.github.komyagin.dao.NoticeSqlRepository;
import io.github.komyagin.dao.PersonRepository;
import io.github.komyagin.dao.PersonSqlRepository;
import io.github.komyagin.model.Notice;
import io.github.komyagin.model.Person;

import java.util.List;
import java.util.Optional;

/**
 * Бизнес-логика людей.
 *
 * <p>Репозиторий передаётся извне, а не создаётся внутри, — иначе контроллер
 * нельзя было бы протестировать без живой базы.
 */
public class PersonService {

    private final PersonRepository people;
    private final NoticeRepository notices;

    public PersonService() {
        this(new PersonSqlRepository(), new NoticeSqlRepository());
    }

    public PersonService(PersonRepository people, NoticeRepository notices) {
        this.people = people;
        this.notices = notices;
    }

    public List<Person> findAll() {
        return people.findAll();
    }

    public Optional<Person> findById(int id) {
        return people.findById(id);
    }

    public boolean exists(int id) {
        return people.findById(id).isPresent();
    }

    public Person create(Person person) {
        return people.create(person);
    }

    public boolean update(Person person) {
        return people.update(person);
    }

    /**
     * Удаляет человека вместе со всеми его объявлениями. Объявления снимаются
     * каскадом на стороне базы (FK с {@code ON DELETE CASCADE}), поэтому одна
     * инструкция оказывается и атомарной, и достаточной.
     *
     * @return {@code false}, если человека нет
     */
    public boolean delete(int id) {
        return people.delete(id);
    }

    public List<Notice> noticesOf(int personId) {
        return notices.findByPersonId(personId);
    }
}
