package io.github.komyagin.dao;

import io.github.komyagin.model.Category;
import io.github.komyagin.model.Notice;
import io.github.komyagin.util.ConnectionFactory;
import io.github.komyagin.util.DataAccessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class NoticeSqlRepository implements NoticeRepository {

    private static final Logger logger = LoggerFactory.getLogger(NoticeSqlRepository.class);

    private static final String COLUMNS =
            "id, person_id, header, body, tel_number, created_date, updated_date, category";

    private static final String SELECT_BY_ID = "SELECT " + COLUMNS + " FROM lab.notice WHERE id = ?";
    private static final String SELECT_ALL = "SELECT " + COLUMNS + " FROM lab.notice ORDER BY id";
    private static final String SELECT_BY_PERSON_ID =
            "SELECT " + COLUMNS + " FROM lab.notice WHERE person_id = ? ORDER BY id";
    private static final String INSERT = "INSERT INTO lab.notice "
            + "(person_id, header, body, tel_number, created_date, updated_date, category) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?)";
    private static final String UPDATE = "UPDATE lab.notice SET person_id = ?, header = ?, body = ?, "
            + "tel_number = ?, updated_date = ?, category = ? WHERE id = ?";
    private static final String DELETE = "DELETE FROM lab.notice WHERE id = ?";

    @Override
    public Optional<Notice> findById(int id) {
        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_BY_ID)) {
            statement.setInt(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(map(resultSet)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw onSqlFailure("не удалось прочитать объявление по id=" + id, e);
        }
    }

    @Override
    public List<Notice> findAll() {
        return query(SELECT_ALL, null);
    }

    @Override
    public List<Notice> findByPersonId(int personId) {
        return query(SELECT_BY_PERSON_ID, personId);
    }

    @Override
    public Notice create(Notice notice) {
        LocalDateTime now = now();
        notice.setCreatedLocalDateTime(now);
        notice.setUpdatedLocalDateTime(now);

        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(INSERT, new String[]{"id"})) {
            statement.setInt(1, notice.getPersonId());
            statement.setString(2, notice.getHeader());
            statement.setString(3, notice.getBody());
            statement.setString(4, notice.getTelNumber());
            statement.setTimestamp(5, Timestamp.valueOf(notice.getCreatedLocalDateTime()));
            statement.setTimestamp(6, Timestamp.valueOf(notice.getUpdatedLocalDateTime()));
            statement.setString(7, nameOf(notice));
            if (statement.executeUpdate() != 1) {
                throw new DataAccessException("База не сообщила, что объявление добавлено");
            }
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new DataAccessException("База не вернула идентификатор добавленного объявления");
                }
                notice.setId(keys.getInt(1));
            }
            logger.debug("Created notice id={}", notice.getId());
            return notice;
        } catch (SQLException e) {
            throw onSqlFailure("не удалось добавить объявление", e);
        }
    }

    @Override
    public boolean update(Notice notice) {
        // Дату создания обновляющий запрос не трогает, а дата изменения ставится
        // на сервере: клиенту она диктовать нечего.
        notice.setUpdatedLocalDateTime(now());

        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(UPDATE)) {
            statement.setInt(1, notice.getPersonId());
            statement.setString(2, notice.getHeader());
            statement.setString(3, notice.getBody());
            statement.setString(4, notice.getTelNumber());
            statement.setTimestamp(5, Timestamp.valueOf(notice.getUpdatedLocalDateTime()));
            statement.setString(6, nameOf(notice));
            statement.setInt(7, notice.getId());
            return statement.executeUpdate() == 1;
        } catch (SQLException e) {
            throw onSqlFailure("не удалось обновить объявление id=" + notice.getId(), e);
        }
    }

    @Override
    public boolean delete(int id) {
        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(DELETE)) {
            statement.setInt(1, id);
            return statement.executeUpdate() == 1;
        } catch (SQLException e) {
            throw onSqlFailure("не удалось удалить объявление id=" + id, e);
        }
    }

    private static List<Notice> query(String sql, Integer personId) {
        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (personId != null) {
                statement.setInt(1, personId);
            }
            try (ResultSet resultSet = statement.executeQuery()) {
                List<Notice> notices = new ArrayList<>();
                while (resultSet.next()) {
                    notices.add(map(resultSet));
                }
                return notices;
            }
        } catch (SQLException e) {
            throw onSqlFailure("не удалось прочитать список объявлений", e);
        }
    }

    /**
     * Колонка {@code TIMESTAMP} хранит только микросекунды, а {@code LocalDateTime.now()}
     * на части платформ отдаёт наносекунды. Без усечения записанное значение не
     * совпадает с прочитанным: на macOS часы идут с шагом в микросекунду и разница
     * не видна, на Linux тест падал. Усекаем там, где ставим дату, — тогда то, что
     * уходит в базу, ровно равно тому, что из неё возвращается.
     */
    private static LocalDateTime now() {
        return LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
    }

    private static String nameOf(Notice notice) {
        return notice.getCategory() == null ? null : notice.getCategory().name();
    }

    private static Notice map(ResultSet resultSet) throws SQLException {
        return new Notice(
                resultSet.getInt("id"),
                resultSet.getInt("person_id"),
                resultSet.getString("header"),
                resultSet.getString("body"),
                resultSet.getString("tel_number"),
                toLocalDateTime(resultSet.getTimestamp("created_date")),
                toLocalDateTime(resultSet.getTimestamp("updated_date")),
                Category.from(resultSet.getString("category")));
    }

    private static LocalDateTime toLocalDateTime(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toLocalDateTime();
    }

    private static DataAccessException onSqlFailure(String what, SQLException cause) {
        logger.error("{}: {}", what, cause.getMessage(), cause);
        return new DataAccessException(what + ": " + cause.getMessage(), cause);
    }
}
