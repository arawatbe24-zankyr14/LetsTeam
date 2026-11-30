package com.letsteam.dao;

import com.letsteam.model.Role;
import com.letsteam.model.User;
import com.letsteam.util.Db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.Optional;

/**
 * JDBC implementation of {@link UserDao}.
 *
 * <p>All statements are {@link PreparedStatement}s with bound parameters, so user
 * input can never change the shape of the SQL (no SQL injection).</p>
 */
public class JdbcUserDao implements UserDao {

    private static final String COLUMNS =
            "id, full_name, email, password_hash, role, created_at";

    @Override
    public Optional<User> findByEmail(String email) {
        String sql = "SELECT " + COLUMNS + " FROM users WHERE email = ?";
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, email);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(map(rows)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DaoException("Could not look up the user with email " + email, e);
        }
    }

    @Override
    public Optional<User> findById(long id) {
        String sql = "SELECT " + COLUMNS + " FROM users WHERE id = ?";
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(map(rows)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DaoException("Could not look up the user with id " + id, e);
        }
    }

    @Override
    public boolean emailExists(String email) {
        String sql = "SELECT 1 FROM users WHERE email = ?";
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, email);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next();
            }
        } catch (SQLException e) {
            throw new DaoException("Could not check whether the email already exists", e);
        }
    }

    @Override
    public long insert(User user) {
        String sql = "INSERT INTO users (full_name, email, password_hash, role) VALUES (?, ?, ?, ?)";
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, user.getFullName());
            statement.setString(2, user.getEmail());
            statement.setString(3, user.getPasswordHash());
            statement.setString(4, user.getRole().name());
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new DaoException("The database did not return a generated user id", null);
                }
                return keys.getLong(1);
            }
        } catch (SQLException e) {
            throw new DaoException("Could not create the user account", e);
        }
    }

    /** Copies the current row into a {@link User} object. */
    private User map(ResultSet rows) throws SQLException {
        User user = new User();
        user.setId(rows.getLong("id"));
        user.setFullName(rows.getString("full_name"));
        user.setEmail(rows.getString("email"));
        user.setPasswordHash(rows.getString("password_hash"));
        user.setRole(Role.valueOf(rows.getString("role")));
        Timestamp createdAt = rows.getTimestamp("created_at");
        if (createdAt != null) {
            user.setCreatedAt(createdAt.toLocalDateTime());
        }
        return user;
    }
}
