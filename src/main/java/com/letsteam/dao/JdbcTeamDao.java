package com.letsteam.dao;

import com.letsteam.model.AllocationPlan;
import com.letsteam.model.Role;
import com.letsteam.model.Team;
import com.letsteam.model.User;
import com.letsteam.util.Db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of {@link TeamDao}.
 *
 * <p>The member count is read with a small sub query, so the team list needs only one
 * statement. {@link #createTeam(Team)} writes two rows inside one transaction.</p>
 */
public class JdbcTeamDao implements TeamDao {

    private static final String SELECT =
            "SELECT t.id, t.project_id, p.title AS project_title, t.name, t.leader_id, "
                    + "u.full_name AS leader_name, p.max_team_size, "
                    + "(SELECT COUNT(*) FROM team_members mc WHERE mc.team_id = t.id) AS member_count, "
                    + "t.created_at "
                    + "FROM teams t "
                    + "JOIN projects p ON p.id = t.project_id "
                    + "JOIN users u ON u.id = t.leader_id ";

    @Override
    public long createTeam(Team team) {
        String insertTeam = "INSERT INTO teams (project_id, name, leader_id) VALUES (?, ?, ?)";
        String insertLeader = "INSERT INTO team_members (team_id, student_id, project_id) VALUES (?, ?, ?)";

        try (Connection connection = Db.getConnection()) {
            boolean autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                long teamId;
                try (PreparedStatement statement =
                             connection.prepareStatement(insertTeam, Statement.RETURN_GENERATED_KEYS)) {
                    statement.setLong(1, team.getProjectId());
                    statement.setString(2, team.getName());
                    statement.setLong(3, team.getLeaderId());
                    statement.executeUpdate();

                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new DaoException("The database did not return a generated team id", null);
                        }
                        teamId = keys.getLong(1);
                    }
                }

                // The leader is also the first member of the team.
                try (PreparedStatement statement = connection.prepareStatement(insertLeader)) {
                    statement.setLong(1, teamId);
                    statement.setLong(2, team.getLeaderId());
                    statement.setLong(3, team.getProjectId());
                    statement.executeUpdate();
                }

                connection.commit();
                return teamId;
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(autoCommit);
            }
        } catch (SQLException e) {
            throw new DaoException("Could not create the team", e);
        }
    }

    @Override
    public List<Team> findByProject(long projectId) {
        String sql = SELECT + "WHERE t.project_id = ? ORDER BY t.name";
        return queryList(sql, statement -> statement.setLong(1, projectId));
    }

    @Override
    public List<Team> findByStudent(long studentId) {
        String sql = SELECT
                + "JOIN team_members mine ON mine.team_id = t.id "
                + "WHERE mine.student_id = ? ORDER BY p.deadline, t.name";
        return queryList(sql, statement -> statement.setLong(1, studentId));
    }

    @Override
    public Optional<Team> findById(long id) {
        String sql = SELECT + "WHERE t.id = ?";
        return queryOne(sql, statement -> statement.setLong(1, id));
    }

    @Override
    public Optional<Team> findTeamOfStudent(long studentId, long projectId) {
        String sql = SELECT
                + "JOIN team_members mine ON mine.team_id = t.id "
                + "WHERE mine.student_id = ? AND t.project_id = ?";
        return queryOne(sql, statement -> {
            statement.setLong(1, studentId);
            statement.setLong(2, projectId);
        });
    }

    @Override
    public int countMembers(long teamId) {
        String sql = "SELECT COUNT(*) FROM team_members WHERE team_id = ?";
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, teamId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? rows.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new DaoException("Could not count the members of the team", e);
        }
    }

    @Override
    public List<User> findMembers(long teamId) {
        String sql = "SELECT u.id, u.full_name FROM team_members m "
                + "JOIN users u ON u.id = m.student_id "
                + "WHERE m.team_id = ? ORDER BY m.joined_at, u.full_name";

        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, teamId);
            List<User> members = new ArrayList<>();
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    members.add(new User(rows.getLong("id"), rows.getString("full_name"), null, Role.STUDENT));
                }
            }
            return members;
        } catch (SQLException e) {
            throw new DaoException("Could not read the members of the team", e);
        }
    }

    @Override
    public boolean existsName(long projectId, String name) {
        String sql = "SELECT 1 FROM teams WHERE project_id = ? AND name = ?";
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, projectId);
            statement.setString(2, name);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next();
            }
        } catch (SQLException e) {
            throw new DaoException("Could not check the team name", e);
        }
    }

    @Override
    public List<Long> findUnassignedStudentIds(long projectId) {
        String sql = "SELECT u.id FROM users u "
                + "WHERE u.role = 'STUDENT' "
                + "AND NOT EXISTS (SELECT 1 FROM team_members m "
                + "                WHERE m.student_id = u.id AND m.project_id = ?) "
                + "ORDER BY u.id";

        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, projectId);
            List<Long> ids = new ArrayList<>();
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    ids.add(rows.getLong(1));
                }
            }
            return ids;
        } catch (SQLException e) {
            throw new DaoException("Could not read the unassigned students", e);
        }
    }

    @Override
    public void saveAllocation(long projectId, AllocationPlan plan) {
        if (plan.isEmpty()) {
            return;
        }

        String insertTeam = "INSERT INTO teams (project_id, name, leader_id) VALUES (?, ?, ?)";
        String insertMember = "INSERT INTO team_members (team_id, student_id, project_id) VALUES (?, ?, ?)";

        try (Connection connection = Db.getConnection()) {
            boolean autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                // New teams first, so the memberships of the filled seats cannot block them.
                for (AllocationPlan.NewTeam team : plan.getNewTeams()) {
                    long teamId = insertTeamRow(connection, insertTeam, projectId, team);
                    insertMemberRows(connection, insertMember, teamId, projectId, team.getStudentIds());
                }
                for (AllocationPlan.SeatFill fill : plan.getSeatFills()) {
                    insertMemberRows(connection, insertMember, fill.getTeamId(), projectId,
                            fill.getStudentIds());
                }

                connection.commit();
            } catch (SQLException e) {
                // One refused row means the whole run is undone.
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(autoCommit);
            }
        } catch (SQLException e) {
            throw new DaoException("Could not save the random allocation", e);
        }
    }

    /** Inserts one new team of the plan; the first student becomes its leader. */
    private long insertTeamRow(Connection connection, String sql, long projectId,
                               AllocationPlan.NewTeam team) throws SQLException {

        try (PreparedStatement statement =
                     connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, projectId);
            statement.setString(2, team.getName());
            statement.setLong(3, team.getStudentIds().get(0));
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("The database did not return a generated team id");
                }
                return keys.getLong(1);
            }
        }
    }

    /** Inserts the membership rows of one team inside the running transaction. */
    private void insertMemberRows(Connection connection, String sql, long teamId, long projectId,
                                  List<Long> studentIds) throws SQLException {

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (Long studentId : studentIds) {
                statement.setLong(1, teamId);
                statement.setLong(2, studentId);
                statement.setLong(3, projectId);
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    /** Runs a list query after letting the caller bind its parameters. */
    private List<Team> queryList(String sql, ParameterBinder binder) {
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            binder.bind(statement);
            List<Team> teams = new ArrayList<>();
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    teams.add(map(rows));
                }
            }
            return teams;
        } catch (SQLException e) {
            throw new DaoException("Could not read the teams", e);
        }
    }

    /** Runs a query that returns zero or one team. */
    private Optional<Team> queryOne(String sql, ParameterBinder binder) {
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            binder.bind(statement);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(map(rows)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DaoException("Could not read the team", e);
        }
    }

    /** Copies the current row into a {@link Team} object. */
    private Team map(ResultSet rows) throws SQLException {
        Team team = new Team();
        team.setId(rows.getLong("id"));
        team.setProjectId(rows.getLong("project_id"));
        team.setProjectTitle(rows.getString("project_title"));
        team.setName(rows.getString("name"));
        team.setLeaderId(rows.getLong("leader_id"));
        team.setLeaderName(rows.getString("leader_name"));
        team.setMemberCount(rows.getInt("member_count"));
        team.setMaxTeamSize(rows.getInt("max_team_size"));
        Timestamp createdAt = rows.getTimestamp("created_at");
        if (createdAt != null) {
            team.setCreatedAt(createdAt.toLocalDateTime());
        }
        return team;
    }

    /** Small functional interface so queries can bind parameters. */
    @FunctionalInterface
    private interface ParameterBinder {
        void bind(PreparedStatement statement) throws SQLException;
    }
}
