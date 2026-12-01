package com.letsteam;

import com.letsteam.dao.JdbcJoinRequestDao;
import com.letsteam.dao.JdbcProjectDao;
import com.letsteam.dao.JdbcTeamDao;
import com.letsteam.model.JoinRequest;
import com.letsteam.model.Project;
import com.letsteam.model.Role;
import com.letsteam.model.Team;
import com.letsteam.service.TeamService;
import com.letsteam.service.ValidationException;
import com.letsteam.util.Db;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * End-to-end test of team formation against the real database.
 *
 * <p>The service tests use fake DAOs; this test uses the real JDBC DAOs and the real
 * tables, so it also proves the transactions, the database constraints and the
 * capacity checks that only exist in SQL.</p>
 *
 * <p>Every row it creates is removed again in {@link #cleanUp()}.</p>
 */
class TeamWorkflowIntegrationTest {

    private static final String PREFIX = "phase3.test.";
    private static final String TEACHER_EMAIL = PREFIX + "teacher@example.com";
    private static final String LEADER_EMAIL = PREFIX + "leader@example.com";
    private static final String STUDENT_EMAIL = PREFIX + "student@example.com";
    private static final String THIRD_EMAIL = PREFIX + "third@example.com";

    private final TeamService service = new TeamService();
    private final JdbcProjectDao projectDao = new JdbcProjectDao();
    private final JdbcTeamDao teamDao = new JdbcTeamDao();
    private final JdbcJoinRequestDao requestDao = new JdbcJoinRequestDao();

    private long teacherId;
    private long leaderId;
    private long studentId;
    private long thirdId;

    @BeforeEach
    void setUp() throws Exception {
        try (Connection connection = Db.getConnection()) {
            deleteTestData(connection);
            teacherId = insertUser(connection, "Phase3 Teacher", TEACHER_EMAIL, Role.TEACHER);
            leaderId = insertUser(connection, "Phase3 Leader", LEADER_EMAIL, Role.STUDENT);
            studentId = insertUser(connection, "Phase3 Student", STUDENT_EMAIL, Role.STUDENT);
            thirdId = insertUser(connection, "Phase3 Third", THIRD_EMAIL, Role.STUDENT);
        }
    }

    @AfterEach
    void cleanUp() throws Exception {
        try (Connection connection = Db.getConnection()) {
            deleteTestData(connection);
        }
    }

    @Test
    @DisplayName("Full workflow: create team, request, approve, accept, member added")
    void fullWorkflow() throws Exception {
        long projectId = insertProject("Phase 3 Workflow", 2, 4);

        Team team = service.createTeam(leaderId, projectId, "Integration Team");
        assertEquals(1, teamDao.countMembers(team.getId()));
        assertEquals(1, team.getMemberCount());

        service.requestToJoin(studentId, team.getId(), "I would like to join");
        JoinRequest request = requestDao.findByTeamAndStudent(team.getId(), studentId).orElseThrow();
        assertTrue(request.isPending());

        service.approve(leaderId, request.getId());
        assertEquals(JoinRequest.Status.APPROVED,
                requestDao.findById(request.getId()).orElseThrow().getStatus());
        assertEquals(1, teamDao.countMembers(team.getId()), "approval alone must not add a member");

        service.accept(studentId, request.getId());
        assertEquals(JoinRequest.Status.ACCEPTED,
                requestDao.findById(request.getId()).orElseThrow().getStatus());
        assertEquals(2, teamDao.countMembers(team.getId()));
        assertTrue(teamDao.findTeamOfStudent(studentId, projectId).isPresent());
    }

    @Test
    @DisplayName("Reject and decline close the request without adding a member")
    void rejectAndDecline() throws Exception {
        long projectId = insertProject("Phase 3 Reject", 2, 4);
        Team team = service.createTeam(leaderId, projectId, "Reject Team");

        service.requestToJoin(studentId, team.getId(), null);
        long first = requestDao.findByTeamAndStudent(team.getId(), studentId).orElseThrow().getId();
        service.reject(leaderId, first);
        assertEquals(JoinRequest.Status.REJECTED,
                requestDao.findById(first).orElseThrow().getStatus());

        service.requestToJoin(thirdId, team.getId(), null);
        long second = requestDao.findByTeamAndStudent(team.getId(), thirdId).orElseThrow().getId();
        service.approve(leaderId, second);
        service.decline(thirdId, second);

        assertEquals(JoinRequest.Status.DECLINED,
                requestDao.findById(second).orElseThrow().getStatus());
        assertEquals(1, teamDao.countMembers(team.getId()));
    }

    @Test
    @DisplayName("A student cannot be in two teams of the same project")
    void oneTeamPerProject() throws Exception {
        long projectId = insertProject("Phase 3 One Team", 3, 5);
        Team mine = service.createTeam(studentId, projectId, "Mine");
        Team other = service.createTeam(leaderId, projectId, "Other");

        assertTrue(mine.getId() != other.getId());
        ValidationException join = assertThrows(ValidationException.class,
                () -> service.requestToJoin(studentId, other.getId(), null));
        assertTrue(join.getFieldErrors().containsKey("team"));

        ValidationException second = assertThrows(ValidationException.class,
                () -> service.createTeam(studentId, projectId, "Mine again"));
        assertTrue(second.getFieldErrors().containsKey("teamName"));
    }

    @Test
    @DisplayName("Duplicate pending requests are refused by the service")
    void duplicateRequestRefused() throws Exception {
        long projectId = insertProject("Phase 3 Duplicate", 2, 4);
        Team team = service.createTeam(leaderId, projectId, "Duplicate Team");
        service.requestToJoin(studentId, team.getId(), null);

        assertThrows(ValidationException.class,
                () -> service.requestToJoin(studentId, team.getId(), null));
        assertEquals(1, countRequests(team.getId(), studentId));
    }

    @Test
    @DisplayName("Maximum team size is enforced when the leader approves")
    void capacityEnforcedOnApproval() throws Exception {
        long projectId = insertProject("Phase 3 Capacity", 2, 2);
        Team team = service.createTeam(leaderId, projectId, "Full Team");

        // The third student asks while a seat is still free.
        service.requestToJoin(thirdId, team.getId(), null);
        long second = requestDao.findByTeamAndStudent(team.getId(), thirdId).orElseThrow().getId();

        // Now the second seat is taken, so the pending request can no longer be approved.
        service.requestToJoin(studentId, team.getId(), null);
        long first = requestDao.findByTeamAndStudent(team.getId(), studentId).orElseThrow().getId();
        service.approve(leaderId, first);
        service.accept(studentId, first);
        assertEquals(2, teamDao.countMembers(team.getId()));

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.approve(leaderId, second));
        assertTrue(error.getFieldErrors().containsKey("request"));
        assertEquals(2, teamDao.countMembers(team.getId()));
    }

    @Test
    @DisplayName("Maximum team size is enforced when the student accepts")
    void capacityEnforcedOnAccept() throws Exception {
        long projectId = insertProject("Phase 3 Capacity Accept", 2, 2);
        Team team = service.createTeam(leaderId, projectId, "Almost Full");

        service.requestToJoin(studentId, team.getId(), null);
        long first = requestDao.findByTeamAndStudent(team.getId(), studentId).orElseThrow().getId();
        service.approve(leaderId, first);

        service.requestToJoin(thirdId, team.getId(), null);
        long second = requestDao.findByTeamAndStudent(team.getId(), thirdId).orElseThrow().getId();
        service.approve(leaderId, second);

        service.accept(studentId, first);
        assertEquals(2, teamDao.countMembers(team.getId()));

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.accept(thirdId, second));
        assertTrue(error.getFieldErrors().containsKey("request"));
        assertEquals(2, teamDao.countMembers(team.getId()));
    }

    @Test
    @DisplayName("The database itself refuses a second membership in the same project")
    void databaseRefusesDuplicateMembership() throws Exception {
        long projectId = insertProject("Phase 3 Constraint", 3, 5);
        Team mine = service.createTeam(studentId, projectId, "Constraint Mine");
        Team other = service.createTeam(leaderId, projectId, "Constraint Other");

        assertThrows(SQLException.class, () -> {
            try (Connection connection = Db.getConnection();
                 PreparedStatement statement = connection.prepareStatement(
                         "INSERT INTO team_members (team_id, student_id, project_id) VALUES (?, ?, ?)")) {
                statement.setLong(1, other.getId());
                statement.setLong(2, studentId);
                statement.setLong(3, projectId);
                statement.executeUpdate();
            }
        });
        assertEquals(1, teamDao.countMembers(mine.getId()));
        assertEquals(1, teamDao.countMembers(other.getId()));
    }

    // ------------------------------------------------------------------ test helpers

    private long insertProject(String title, int min, int max) {
        Project project = new Project();
        project.setTeacherId(teacherId);
        project.setTitle(title);
        project.setDescription("Created by TeamWorkflowIntegrationTest");
        project.setDeadline(LocalDate.now().plusDays(30));
        project.setMinTeamSize(min);
        project.setMaxTeamSize(max);
        return projectDao.insert(project);
    }

    private long insertUser(Connection connection, String fullName, String email, Role role)
            throws SQLException {
        String sql = "INSERT INTO users (full_name, email, password_hash, role) VALUES (?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql,
                Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, fullName);
            statement.setString(2, email);
            statement.setString(3, "not-a-real-hash");
            statement.setString(4, role.name());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    private int countRequests(long teamId, long studentId) throws SQLException {
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT COUNT(*) FROM join_requests WHERE team_id = ? AND student_id = ?")) {
            statement.setLong(1, teamId);
            statement.setLong(2, studentId);
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                return rows.getInt(1);
            }
        }
    }

    /** Removes everything this test created, children first. */
    private void deleteTestData(Connection connection) throws SQLException {
        String testUsers = "SELECT id FROM users WHERE email LIKE 'phase3.test.%'";
        String testProjects = "SELECT id FROM projects WHERE teacher_id IN (" + testUsers + ")";
        String testTeams = "SELECT id FROM teams WHERE project_id IN (" + testProjects + ")";

        execute(connection, "DELETE FROM join_requests WHERE team_id IN (" + testTeams + ")");
        execute(connection, "DELETE FROM team_members WHERE team_id IN (" + testTeams + ")");
        execute(connection, "DELETE FROM teams WHERE project_id IN (" + testProjects + ")");
        execute(connection, "DELETE FROM projects WHERE teacher_id IN (" + testUsers + ")");
        execute(connection, "DELETE FROM users WHERE email LIKE 'phase3.test.%'");
    }

    private void execute(Connection connection, String sql) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.executeUpdate();
        }
    }
}
