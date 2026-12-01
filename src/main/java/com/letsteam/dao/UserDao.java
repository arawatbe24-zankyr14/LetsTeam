package com.letsteam.dao;

import com.letsteam.model.User;

import java.util.Optional;

/**
 * Data access interface for the {@code users} table.
 *
 * <p>The rest of the application depends on this interface, not on JDBC. That makes
 * it possible to test the service layer with a simple in-memory implementation and
 * keeps the SQL in one place ({@link JdbcUserDao}).</p>
 */
public interface UserDao {

    /** Finds a user by email address. Emails are stored in lower case. */
    Optional<User> findByEmail(String email);

    /** Finds a user by primary key. */
    Optional<User> findById(long id);

    /** True when an account with this email already exists. */
    boolean emailExists(String email);

    /**
     * Inserts a new user and returns the generated id.
     * The caller must already have set the password hash.
     */
    long insert(User user);
}
