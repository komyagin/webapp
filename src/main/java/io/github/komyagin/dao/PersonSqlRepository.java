package io.github.komyagin.dao;

import io.github.komyagin.model.Category;
import io.github.komyagin.model.Person;
import io.github.komyagin.util.ConnectionFactory;
import io.github.komyagin.util.DataAccessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PersonSqlRepository implements PersonRepository {

    private static final Logger logger = LoggerFactory.getLogger(PersonSqlRepository.class);

    // Колонки перечислены явно: SELECT * ломает разбор результата при любом
    // изменении порядка или состава полей в таблице.
    private static final String COLUMNS = "id, first_name, last_name, email, category";

    private static final String SELECT_BY_ID = "SELECT " + COLUMNS + " FROM lab.person WHERE id = ?";
    private static final String SELECT_ALL = "SELECT " + COLUMNS + " FROM lab.person ORDER BY id";
    private static final String INSERT = "INSERT INTO lab.person (first_name, last_name, email, category) "
            + "VALUES (?, ?, ?, ?)";
    private static final String UPDATE = "UPDATE lab.person SET first_name = ?, last_name = ?, email = ?, "
            + "category = ? WHERE id = ?";
    private static final String DELETE = "DELETE FROM lab.person WHERE id = ?";

    @Override
    public Optional<Person> findById(int id) {
        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_BY_ID)) {
            statement.setInt(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(map(resultSet)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw onSqlFailure("не удалось прочитать человека по id=" + id, e);
        }
    }

    @Override
    public List<Person> findAll() {
        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_ALL);
             ResultSet resultSet = statement.executeQuery()) {
            List<Person> people = new ArrayList<>();
            while (resultSet.next()) {
                people.add(map(resultSet));
            }
            return people;
        } catch (SQLException e) {
            throw onSqlFailure("не удалось прочитать список людей", e);
        }
    }

    @Override
    public Person create(Person person) {
        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(INSERT, new String[]{"id"})) {
            bind(statement, person);
            if (statement.executeUpdate() != 1) {
                throw new DataAccessException("База не сообщила, что человек добавлен");
            }
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new DataAccessException("База не вернула идентификатор добавленного человека");
                }
                person.setId(keys.getInt(1));
            }
            logger.debug("Created person id={}", person.getId());
            return person;
        } catch (SQLException e) {
            throw onSqlFailure("не удалось добавить человека", e);
        }
    }

    @Override
    public boolean update(Person person) {
        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(UPDATE)) {
            bind(statement, person);
            statement.setInt(5, person.getId());
            // Количество затронутых строк и есть ответ на вопрос «есть ли такой человек»,
            // отдельный предварительный SELECT для этого не нужен и гонок не убирает.
            return statement.executeUpdate() == 1;
        } catch (SQLException e) {
            throw onSqlFailure("не удалось обновить человека id=" + person.getId(), e);
        }
    }

    @Override
    public boolean delete(int id) {
        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(DELETE)) {
            statement.setInt(1, id);
            return statement.executeUpdate() == 1;
        } catch (SQLException e) {
            throw onSqlFailure("не удалось удалить человека id=" + id, e);
        }
    }

    private static void bind(PreparedStatement statement, Person person) throws SQLException {
        statement.setString(1, person.getFirstName());
        statement.setString(2, person.getLastName());
        statement.setString(3, person.getEmail());
        statement.setString(4, person.getCategory() == null ? null : person.getCategory().name());
    }

    private static Person map(ResultSet resultSet) throws SQLException {
        return new Person(
                resultSet.getInt("id"),
                resultSet.getString("first_name"),
                resultSet.getString("last_name"),
                resultSet.getString("email"),
                Category.from(resultSet.getString("category")));
    }

    private static DataAccessException onSqlFailure(String what, SQLException cause) {
        logger.error("{}: {}", what, cause.getMessage(), cause);
        return new DataAccessException(what + ": " + cause.getMessage(), cause);
    }
}
