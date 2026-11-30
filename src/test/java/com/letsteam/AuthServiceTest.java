package com.letsteam;

import com.letsteam.model.Role;
import com.letsteam.model.User;
import com.letsteam.service.AuthService;
import com.letsteam.service.ValidationException;
import com.letsteam.util.Db;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for Phase 1 (registration and login) against the real database.
 *
 * <p>Every test account uses the {@code phase1.test.} prefix and is deleted before and
 * after the tests, so the seeded demo data is never touched.</p>
 */
class AuthServiceTest {

    private static final String TEST_PREFIX = "phase1.test.";
    private static final String PASSWORD = "Secret123!";

    private final AuthService authService = new AuthService();

    @BeforeEach
    void removeOldTestAccounts() {
        deleteTestAccounts();
    }

    @AfterAll
    static void removeTestAccountsAfterTests() {
        deleteTestAccounts();
    }

    @Test
    @DisplayName("A student can register and then log in")
    void registersStudentAndLogsIn() throws ValidationException {
        String email = TEST_PREFIX + "ada@example.com";

        User created = authService.registerStudent("Ada Lovelace", email, PASSWORD, PASSWORD);

        assertTrue(created.getId() > 0, "the database should generate an id");
        assertEquals(Role.STUDENT, created.getRole());
        assertEquals(email, created.getEmail());
        assertNotEquals(PASSWORD, created.getPasswordHash(), "the password must be stored hashed");

        Optional<User> loggedIn = authService.login(email, PASSWORD);
        assertTrue(loggedIn.isPresent(), "the new account should be able to log in");
        assertEquals(created.getId(), loggedIn.get().getId());
        assertEquals("Ada Lovelace", loggedIn.get().getFullName());
    }

    @Test
    @DisplayName("Registration always creates a STUDENT, never a teacher")
    void registrationCannotCreateTeacher() throws ValidationException {
        User created = authService.registerStudent(
                "Grace Hopper", TEST_PREFIX + "grace@example.com", PASSWORD, PASSWORD);

        assertEquals(Role.STUDENT, created.getRole());
        assertFalse(created.isTeacher());
    }

    @Test
    @DisplayName("A duplicate email address is rejected")
    void rejectsDuplicateEmail() throws ValidationException {
        String email = TEST_PREFIX + "dup@example.com";
        authService.registerStudent("First Student", email, PASSWORD, PASSWORD);

        ValidationException error = assertThrows(ValidationException.class,
                () -> authService.registerStudent("Second Student", email, PASSWORD, PASSWORD));

        assertTrue(error.getFieldErrors().containsKey("email"));
        assertEquals(1, countAccounts(email), "no second row should be inserted");
    }

    @Test
    @DisplayName("A wrong password is rejected")
    void rejectsWrongPassword() throws ValidationException {
        String email = TEST_PREFIX + "wrong@example.com";
        authService.registerStudent("Alan Turing", email, PASSWORD, PASSWORD);

        assertTrue(authService.login(email, "NotThePassword1!").isEmpty());
        assertTrue(authService.login(email, "").isEmpty());
        assertTrue(authService.login(TEST_PREFIX + "unknown@example.com", PASSWORD).isEmpty());
    }

    @Test
    @DisplayName("Invalid registration data produces one message per field")
    void rejectsInvalidInput() {
        ValidationException error = assertThrows(ValidationException.class,
                () -> authService.registerStudent("   ", "not-an-email", "short", "different"));

        assertEquals("Please enter your full name.", error.getFieldErrors().get("fullName"));
        assertTrue(error.getFieldErrors().containsKey("email"));
        assertTrue(error.getFieldErrors().containsKey("password"));
        assertFalse(error.getFieldErrors().containsKey("confirmPassword"),
                "the mismatch is only reported when the password itself is long enough");
    }

    @Test
    @DisplayName("Two accounts with the same password get different hashes")
    void usesUniqueSaltPerPassword() throws ValidationException {
        String emailA = TEST_PREFIX + "salt.a@example.com";
        String emailB = TEST_PREFIX + "salt.b@example.com";

        User a = authService.registerStudent("Student A", emailA, PASSWORD, PASSWORD);
        User b = authService.registerStudent("Student B", emailB, PASSWORD, PASSWORD);

        assertNotEquals(a.getPasswordHash(), b.getPasswordHash());
    }

    /** Number of rows in users for this exact email address. */
    private int countAccounts(String email) {
        String sql = "SELECT COUNT(*) FROM users WHERE email = ?";
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, email);
            try (var rows = statement.executeQuery()) {
                rows.next();
                return rows.getInt(1);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not count the test accounts", e);
        }
    }

    /** Removes every account created by these tests. */
    private static void deleteTestAccounts() {
        String sql = "DELETE FROM users WHERE email LIKE ?";
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, TEST_PREFIX + "%");
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Could not remove the test accounts", e);
        }
    }
}
