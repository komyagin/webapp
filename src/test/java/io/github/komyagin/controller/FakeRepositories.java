package io.github.komyagin.controller;

import io.github.komyagin.dao.NoticeRepository;
import io.github.komyagin.dao.PersonRepository;
import io.github.komyagin.model.Notice;
import io.github.komyagin.model.Person;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Дешёвые хранилища в памяти: контроллеры можно проверить на статусы и ответы,
 * не поднимая базу.
 */
final class FakeRepositories {

    private FakeRepositories() {
    }

    static class People implements PersonRepository {

        final List<Person> stored = new ArrayList<>();
        final AtomicInteger sequence = new AtomicInteger();

        @Override
        public Optional<Person> findById(int id) {
            return stored.stream().filter(person -> person.getId() == id).findFirst();
        }

        @Override
        public List<Person> findAll() {
            return List.copyOf(stored);
        }

        @Override
        public Person create(Person person) {
            person.setId(sequence.incrementAndGet());
            // Копия, а не сама ссылка: настоящий репозиторий тоже не держит
            // переданный объект, и изменение его полей клиентом не должно
            // незаметно менять то, что «лежит в базе».
            stored.add(copy(person));
            return person;
        }

        @Override
        public boolean update(Person person) {
            int index = indexOf(person.getId());
            if (index < 0) {
                return false;
            }
            stored.set(index, copy(person));
            return true;
        }

        private static Person copy(Person person) {
            return new Person(person.getId(), person.getFirstName(), person.getLastName(),
                    person.getEmail(), person.getCategory());
        }

        @Override
        public boolean delete(int id) {
            int index = indexOf(id);
            if (index < 0) {
                return false;
            }
            stored.remove(index);
            return true;
        }

        private int indexOf(int id) {
            for (int i = 0; i < stored.size(); i++) {
                if (stored.get(i).getId() == id) {
                    return i;
                }
            }
            return -1;
        }
    }

    static class Notices implements NoticeRepository {

        final List<Notice> stored = new ArrayList<>();
        final AtomicInteger sequence = new AtomicInteger();

        @Override
        public Optional<Notice> findById(int id) {
            return stored.stream().filter(notice -> notice.getId() == id).findFirst();
        }

        @Override
        public List<Notice> findAll() {
            return List.copyOf(stored);
        }

        @Override
        public List<Notice> findByPersonId(int personId) {
            return stored.stream().filter(notice -> notice.getPersonId() == personId)
                    .collect(java.util.stream.Collectors.toList());
        }

        @Override
        public Notice create(Notice notice) {
            notice.setId(sequence.incrementAndGet());
            stored.add(copy(notice));
            return notice;
        }

        @Override
        public boolean update(Notice notice) {
            int index = indexOf(notice.getId());
            if (index < 0) {
                return false;
            }
            stored.set(index, copy(notice));
            return true;
        }

        private static Notice copy(Notice notice) {
            return new Notice(notice.getId(), notice.getPersonId(), notice.getHeader(), notice.getBody(),
                    notice.getTelNumber(), notice.getCreatedLocalDateTime(), notice.getUpdatedLocalDateTime(),
                    notice.getCategory());
        }

        @Override
        public boolean delete(int id) {
            int index = indexOf(id);
            if (index < 0) {
                return false;
            }
            stored.remove(index);
            return true;
        }

        private int indexOf(int id) {
            for (int i = 0; i < stored.size(); i++) {
                if (stored.get(i).getId() == id) {
                    return i;
                }
            }
            return -1;
        }
    }
}
