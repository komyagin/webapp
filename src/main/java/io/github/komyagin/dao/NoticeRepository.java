package io.github.komyagin.dao;

import io.github.komyagin.model.Notice;

import java.util.List;
import java.util.Optional;

public interface NoticeRepository {

    Optional<Notice> findById(int id);

    List<Notice> findAll();

    List<Notice> findByPersonId(int personId);

    /**
     * @return сохранённое объявление с проставленным идентификатором
     */
    Notice create(Notice notice);

    /**
     * @return {@code false}, если объявления с таким идентификатором нет
     */
    boolean update(Notice notice);

    /**
     * @return {@code false}, если объявления с таким идентификатором нет
     */
    boolean delete(int id);
}
