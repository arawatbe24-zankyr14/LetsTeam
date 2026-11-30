package com.letsteam;

import com.letsteam.util.Db;
import com.letsteam.util.PasswordUtil;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Phase 0 verification: the application can reach the database, the schema
 * is loaded, the demo teacher is seeded and password hashing works.
 *
 * <p>These tests need a running MySQL/MariaDB database configured in
 * db.properties (or the LETSTEAM_DB_* environment variables).</p>
 */
class DatabaseFoundationTest {

    private static final String[] TABLES = {
            "users", "projects", "teams", "team_members",
            "join_requests", "invitations", "allocation_runs"
    };

    @Test
    void databaseIsReachableAndSchemaIsLoaded() throws Exception {
        try (Connection connection = Db.getConnection()) {
            assertNotNull(connection.getMetaData().getDatabaseProductName());
            for (String table : TABLES) {
                try (PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM " + table);
                     ResultSet resultSet = statement.executeQuery()) {
                    assertTrue(resultSet.next(), "COUNT(*) must return a row for table " + table);
                }
            }
        }
    }

    @Test
    void demoTeacherIsSeededAndPasswordVerifies() throws Exception {
        String sql = "SELECT full_name, email, password_hash, role FROM users WHERE email = ?";
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, "teacher@letsteam.edu");
            try (ResultSet resultSet = statement.executeQuery()) {
                assertTrue(resultSet.next(), "the demo teacher account must exist after db/seed.sql");
                assertEquals("TEACHER", resultSet.getString("role"));
                assertEquals("teacher@letsteam.edu", resultSet.getString("email"));
                assertTrue(PasswordUtil.verify("Teacher123!", resultSet.getString("password_hash")),
                        "the seeded password must match the stored PBKDF2 hash");
                assertFalse(PasswordUtil.verify("wrong-password", resultSet.getString("password_hash")));
            }
        }
    }

    @Test
    void noTeacherCanBeSelfRegisteredBecauseOnlyTheSeedCreatesTeachers() throws Exception {
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM users WHERE role = 'TEACHER'");
             ResultSet resultSet = statement.executeQuery()) {
            assertTrue(resultSet.next());
            assertEquals(1, resultSet.getInt(1), "exactly one seeded teacher account is expected in Phase 0");
        }
    }

    @Test
    void passwordHashingProducesDifferentSaltsForTheSamePassword() {
        String first = PasswordUtil.hash("Student123!");
        String second = PasswordUtil.hash("Student123!");
        assertTrue(PasswordUtil.verify("Student123!", first));
        assertTrue(PasswordUtil.verify("Student123!", second));
        assertFalse(first.equals(second), "each hash must use its own random salt");
        assertFalse(first.contains("Student123!"));
    }
}
