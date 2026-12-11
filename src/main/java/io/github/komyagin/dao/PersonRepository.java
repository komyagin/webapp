package io.github.komyagin.dao;

import io.github.komyagin.model.Person;

import java.util.List;
import java.util.Optional;

public interface PersonRepository {

    Optional<Person> findById(int id);

    List<Person> findAll();

    /**
     * @return сохранённый человек с проставленным идентификатором
     */
    Person create(Person person);

    /**
     * @return {@code false}, если человека с таким идентификатором нет
     */
    boolean update(Person person);

    /**
     * @return {@code false}, если человека с таким идентификатором нет
     */
    boolean delete(int id);
}
