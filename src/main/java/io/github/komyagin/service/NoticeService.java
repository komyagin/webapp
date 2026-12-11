package io.github.komyagin.service;

import io.github.komyagin.dao.NoticeRepository;
import io.github.komyagin.dao.NoticeSqlRepository;
import io.github.komyagin.model.Notice;

import java.util.List;
import java.util.Optional;

public class NoticeService {

    private final NoticeRepository notices;

    public NoticeService() {
        this(new NoticeSqlRepository());
    }

    public NoticeService(NoticeRepository notices) {
        this.notices = notices;
    }

    public List<Notice> findAll() {
        return notices.findAll();
    }

    public Optional<Notice> findById(int id) {
        return notices.findById(id);
    }

    public List<Notice> findByPersonId(int personId) {
        return notices.findByPersonId(personId);
    }

    public Notice create(Notice notice) {
        return notices.create(notice);
    }

    public boolean update(Notice notice) {
        return notices.update(notice);
    }

    public boolean delete(int id) {
        return notices.delete(id);
    }
}
