package com.letsteam;

import com.letsteam.dao.JdbcProjectDao;
import com.letsteam.dao.ProjectDao;
import com.letsteam.model.Project;
import com.letsteam.model.Role;
import com.letsteam.model.User;
import com.letsteam.service.ProjectService;
import com.letsteam.service.ValidationException;
import com.letsteam.util.Db;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the project rules.
 *
 * <p>The first group uses an in-memory fake DAO, so it tests only the validation
 * logic. The last test uses the real JDBC DAO and the database to prove that a
 * project is really stored and read back.</p>
 */
class ProjectServiceTest {

    /** Simple fake DAO: keeps projects in a list instead of the database. */
    private static class FakeProjectDao implements ProjectDao {
        private final List<Project> projects = new ArrayList<>();
        private long nextId = 1;

        @Override
        public long insert(Project project) {
            long id = nextId++;
            project.setId(id);
            projects.add(project);
            return id;
        }

        @Override
        public List<Project> findByTeacher(long teacherId) {
            return projects.stream().filter(p -> p.getTeacherId() == teacherId).toList();
        }

        @Override
        public List<Project> findAll() {
            return new ArrayList<>(projects);
        }

        @Override
        public Optional<Project> findById(long id) {
            return projects.stream().filter(p -> p.getId() == id).findFirst();
        }
    }

    private String futureDate() {
        return LocalDate.now().plusDays(30).toString();
    }

    @Test
    @DisplayName("A valid project is stored with trimmed text values")
    void createsValidProject() throws Exception {
        FakeProjectDao dao = new FakeProjectDao();
        ProjectService service = new ProjectService(dao);

        Project project = service.create(7, "  Library App  ", "  Build a book lending app  ",
                futureDate(), "3", "5");

        assertEquals(1, dao.findAll().size());
        assertEquals("Library App", project.getTitle());
        assertEquals("Build a book lending app", project.getDescription());
        assertEquals(3, project.getMinTeamSize());
        assertEquals(5, project.getMaxTeamSize());
        assertEquals(7, project.getTeacherId());
        assertNotNull(project.getId());
    }

    @Test
    @DisplayName("Empty title, description and deadline are reported per field")
    void reportsMissingFields() {
        ProjectService service = new ProjectService(new FakeProjectDao());

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.create(1, "  ", "", "", "2", "4"));

        assertEquals(3, error.getFieldErrors().size());
        assertTrue(error.getFieldErrors().containsKey("title"));
        assertTrue(error.getFieldErrors().containsKey("description"));
        assertTrue(error.getFieldErrors().containsKey("deadline"));
    }

    @Test
    @DisplayName("A past deadline is rejected")
    void rejectsPastDeadline() {
        ProjectService service = new ProjectService(new FakeProjectDao());

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.create(1, "Title", "Description",
                        LocalDate.now().minusDays(1).toString(), "2", "4"));

        assertTrue(error.getFieldErrors().containsKey("deadline"));
    }

    @Test
    @DisplayName("The maximum team size cannot be smaller than the minimum")
    void rejectsInvertedTeamSizes() {
        ProjectService service = new ProjectService(new FakeProjectDao());

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.create(1, "Title", "Description", futureDate(), "5", "2"));

        assertTrue(error.getFieldErrors().containsKey("maxTeamSize"));
    }

    @Test
    @DisplayName("Team sizes must be whole numbers inside the allowed range")
    void rejectsInvalidTeamSizes() {
        ProjectService service = new ProjectService(new FakeProjectDao());

        ValidationException notANumber = assertThrows(ValidationException.class,
                () -> service.create(1, "Title", "Description", futureDate(), "two", "4"));
        assertTrue(notANumber.getFieldErrors().containsKey("minTeamSize"));

        ValidationException tooBig = assertThrows(ValidationException.class,
                () -> service.create(1, "Title", "Description", futureDate(), "2", "99"));
        assertTrue(tooBig.getFieldErrors().containsKey("maxTeamSize"));
    }

    @Test
    @DisplayName("A project saved with JDBC is read back by id and by teacher")
    void storesProjectInDatabase() throws Exception {
        JdbcProjectDao projectDao = new JdbcProjectDao();
        ProjectService service = new ProjectService(projectDao);
        String email = "phase2.test.teacher@example.com";

        try (Connection connection = Db.getConnection()) {
            deleteTestData(connection, email);

            long teacherId = insertTeacher(connection, email);

            Project project = service.create(teacherId, "Database Project",
                    "Checks that the DAO really writes rows", futureDate(), "2", "4");

            Optional<Project> loaded = projectDao.findById(project.getId());
            assertTrue(loaded.isPresent(), "the project should be found by id");
            assertEquals("Database Project", loaded.get().getTitle());
            assertEquals("Test Teacher", loaded.get().getTeacherName());
            assertEquals(1, projectDao.findByTeacher(teacherId).size());

            deleteTestData(connection, email);
        }
    }

    /** Inserts a teacher used only by this test. */
    private long insertTeacher(Connection connection, String email) throws Exception {
        String sql = "INSERT INTO users (full_name, email, password_hash, role) VALUES (?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql,
                java.sql.Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, "Test Teacher");
            statement.setString(2, email);
            statement.setString(3, "not-a-real-hash");
            statement.setString(4, Role.TEACHER.name());
            statement.executeUpdate();
            try (java.sql.ResultSet keys = statement.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    /** Removes the projects and the teacher created by this test. */
    private void deleteTestData(Connection connection, String email) throws Exception {
        try (PreparedStatement deleteProjects = connection.prepareStatement(
                "DELETE FROM projects WHERE teacher_id IN (SELECT id FROM users WHERE email = ?)")) {
            deleteProjects.setString(1, email);
            deleteProjects.executeUpdate();
        }
        try (PreparedStatement deleteUser = connection.prepareStatement(
                "DELETE FROM users WHERE email = ?")) {
            deleteUser.setString(1, email);
            deleteUser.executeUpdate();
        }
    }
}
