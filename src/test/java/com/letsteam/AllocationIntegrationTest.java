package com.letsteam;

import com.letsteam.dao.DaoException;
import com.letsteam.dao.JdbcProjectDao;
import com.letsteam.dao.JdbcTeamDao;
import com.letsteam.model.AllocationPlan;
import com.letsteam.model.AllocationResult;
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
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * End-to-end test of the random allocation against the real database.
 *
 * <p>The service rules are already covered by {@link TeamServiceTest} with fake DAOs.
 * This test uses the real JDBC DAOs, so it proves the SQL, the database constraints
 * and the single transaction that the rollback depends on.</p>
 *
 * <p>The candidates of an allocation are all students that are not in a team of the
 * project, so the number of candidates depends on the whole database. The assertions
 * therefore compute the expected counts from {@link JdbcTeamDao#findUnassignedStudentIds}
 * instead of hard-coding them.</p>
 *
 * <p>Every row this test creates is removed again in {@link #cleanUp()}.</p>
 */
class AllocationIntegrationTest {

    private static final String PREFIX = "phase4.test.";
    private static final int STUDENTS = 6;

    private final TeamService service = new TeamService();
    private final JdbcProjectDao projectDao = new JdbcProjectDao();
    private final JdbcTeamDao teamDao = new JdbcTeamDao();

    private long teacherId;
    private long otherTeacherId;
    private final List<Long> studentIds = new ArrayList<>();

    @BeforeEach
    void setUp() throws Exception {
        try (Connection connection = Db.getConnection()) {
            deleteTestData(connection);
            teacherId = insertUser(connection, "Phase4 Teacher", PREFIX + "teacher@example.com",
                    Role.TEACHER);
            otherTeacherId = insertUser(connection, "Phase4 Other", PREFIX + "other@example.com",
                    Role.TEACHER);
            studentIds.clear();
            for (int i = 1; i <= STUDENTS; i++) {
                studentIds.add(insertUser(connection, "Phase4 Student " + i,
                        PREFIX + "student" + i + "@example.com", Role.STUDENT));
            }
        }
    }

    @AfterEach
    void cleanUp() throws Exception {
        try (Connection connection = Db.getConnection()) {
            deleteTestData(connection);
        }
    }

    @Test
    @DisplayName("Allocation fills the free seats of an existing team first")
    void fillsExistingTeamsFirst() throws Exception {
        long projectId = insertProject("Phase 4 Seats", 1, 4);
        Team existing = service.createTeam(studentIds.get(0), projectId, "Existing");
        int candidates = teamDao.findUnassignedStudentIds(projectId).size();
        assertTrue(candidates >= STUDENTS - 1, "the other test students are candidates");

        AllocationResult result = service.allocateRandomly(teacherId, projectId);

        assertEquals(4, teamDao.countMembers(existing.getId()), "the team is filled to its maximum");
        assertEquals(candidates, result.getStudentsAllocated() + result.getStudentsUnassigned());
        assertEquals(0, result.getStudentsUnassigned(), "with a minimum size of 1 everybody fits");
        for (Long studentId : studentIds) {
            assertEquals(1, countMemberships(projectId, studentId),
                    "student " + studentId + " is in exactly one team");
        }
    }

    @Test
    @DisplayName("New teams respect the minimum and maximum team size")
    void respectsTeamSizeLimits() throws Exception {
        long projectId = insertProject("Phase 4 Sizes", 3, 3);
        int candidates = teamDao.findUnassignedStudentIds(projectId).size();
        assertTrue(candidates >= 3, "the test needs at least one full team");

        AllocationResult result = service.allocateRandomly(teacherId, projectId);

        assertEquals(candidates / 3, result.getTeamsCreated());
        assertEquals(candidates % 3, result.getStudentsUnassigned());
        assertEquals(candidates / 3 * 3, result.getStudentsAllocated());
        List<Team> teams = teamDao.findByProject(projectId);
        assertEquals(candidates / 3, teams.size());
        for (Team team : teams) {
            assertEquals(3, teamDao.countMembers(team.getId()), "every new team has three members");
        }
    }

    @Test
    @DisplayName("A second allocation does not duplicate memberships")
    void secondRunChangesNothing() throws Exception {
        long projectId = insertProject("Phase 4 Repeat", 2, 3);

        service.allocateRandomly(teacherId, projectId);
        int teamsAfterFirstRun = teamDao.findByProject(projectId).size();
        int membershipsAfterFirstRun = countMemberships(projectId);
        assertTrue(teamsAfterFirstRun > 0);

        AllocationResult second = service.allocateRandomly(teacherId, projectId);

        assertEquals(0, second.getStudentsAllocated());
        assertEquals(0, second.getTeamsCreated());
        assertEquals(teamsAfterFirstRun, teamDao.findByProject(projectId).size());
        assertEquals(membershipsAfterFirstRun, countMemberships(projectId));
    }

    @Test
    @DisplayName("Students who already have a team are not allocated again")
    void skipsStudentsThatAlreadyHaveATeam() throws Exception {
        long projectId = insertProject("Phase 4 Assigned", 2, 4);
        Team first = service.createTeam(studentIds.get(0), projectId, "Alpha");
        Team second = service.createTeam(studentIds.get(1), projectId, "Beta");

        service.allocateRandomly(teacherId, projectId);

        assertEquals(1, countMemberships(projectId, studentIds.get(0)));
        assertEquals(1, countMemberships(projectId, studentIds.get(1)));
        for (Team team : List.of(first, second)) {
            int members = teamDao.countMembers(team.getId());
            assertTrue(members <= 4, "team " + team.getName() + " has " + members + " members");
        }
    }

    @Test
    @DisplayName("Another teacher cannot run the allocation")
    void otherTeacherIsRefused() throws Exception {
        long projectId = insertProject("Phase 4 Unauthorized", 2, 4);

        assertThrows(ValidationException.class,
                () -> service.allocateRandomly(otherTeacherId, projectId));

        assertTrue(teamDao.findByProject(projectId).isEmpty(), "nothing was written");
    }

    @Test
    @DisplayName("A failed save rolls the whole allocation back")
    void failedSaveRollsBackEverything() throws Exception {
        long projectId = insertProject("Phase 4 Rollback", 2, 4);
        Team existing = service.createTeam(studentIds.get(0), projectId, "Existing");
        int membershipsBefore = countMemberships(projectId);

        AllocationPlan plan = new AllocationPlan();
        plan.addNewTeam("Rollback Team", List.of(studentIds.get(1), studentIds.get(2)));
        // studentIds.get(0) is already a member of this project, so the database refuses
        // this row and the new team created above must disappear again.
        plan.addSeatFill(existing.getId(), List.of(studentIds.get(0)));

        assertThrows(DaoException.class, () -> teamDao.saveAllocation(projectId, plan));

        assertTrue(teamDao.findByProject(projectId).stream()
                        .noneMatch(team -> team.getName().equals("Rollback Team")),
                "the new team was rolled back");
        assertEquals(membershipsBefore, countMemberships(projectId));
    }

    // -------------------------------------------------------------------- helpers

    private long insertProject(String title, int min, int max) {
        Project project = new Project();
        project.setTeacherId(teacherId);
        project.setTitle(title);
        project.setDescription("Created by AllocationIntegrationTest");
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

    /** How many teams of this project the student belongs to. */
    private int countMemberships(long projectId, long studentId) throws SQLException {
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT COUNT(*) FROM team_members WHERE project_id = ? AND student_id = ?")) {
            statement.setLong(1, projectId);
            statement.setLong(2, studentId);
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                return rows.getInt(1);
            }
        }
    }

    /** Number of membership rows of the whole project. */
    private int countMemberships(long projectId) throws SQLException {
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT COUNT(*) FROM team_members WHERE project_id = ?")) {
            statement.setLong(1, projectId);
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                return rows.getInt(1);
            }
        }
    }

    /** Removes everything this test created, children first. */
    private void deleteTestData(Connection connection) throws SQLException {
        String testUsers = "SELECT id FROM users WHERE email LIKE 'phase4.test.%'";
        String testProjects = "SELECT id FROM projects WHERE teacher_id IN (" + testUsers + ")";
        String testTeams = "SELECT id FROM teams WHERE project_id IN (" + testProjects + ")";

        execute(connection, "DELETE FROM join_requests WHERE team_id IN (" + testTeams + ")");
        execute(connection, "DELETE FROM team_members WHERE team_id IN (" + testTeams + ")");
        execute(connection, "DELETE FROM teams WHERE project_id IN (" + testProjects + ")");
        execute(connection, "DELETE FROM projects WHERE teacher_id IN (" + testUsers + ")");
        execute(connection, "DELETE FROM users WHERE email LIKE 'phase4.test.%'");
    }

    private void execute(Connection connection, String sql) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.executeUpdate();
        }
    }
}
