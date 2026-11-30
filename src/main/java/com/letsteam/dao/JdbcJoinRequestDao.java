package com.letsteam.dao;

import com.letsteam.model.JoinRequest;
import com.letsteam.util.Db;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of {@link JoinRequestDao}.
 *
 * <p>{@link #accept(long, long)} is the only method that writes to two tables
 * ({@code team_members} and {@code join_requests}). It runs inside one transaction and
 * locks the request, team and project rows, so two students can never take the last
 * free seat at the same time.</p>
 */
public class JdbcJoinRequestDao implements JoinRequestDao {

    private static final String SELECT =
            "SELECT jr.id, jr.team_id, t.name AS team_name, t.project_id, p.title AS project_title, "
                    + "jr.student_id, u.full_name AS student_name, jr.message, jr.status, "
                    + "jr.created_at, jr.decided_at "
                    + "FROM join_requests jr "
                    + "JOIN teams t ON t.id = jr.team_id "
                    + "JOIN projects p ON p.id = t.project_id "
                    + "JOIN users u ON u.id = jr.student_id ";

    @Override
    public void createOrReset(long teamId, long studentId, String message) {
        String sql = "INSERT INTO join_requests (team_id, student_id, message, status) "
                + "VALUES (?, ?, ?, 'PENDING') "
                + "ON DUPLICATE KEY UPDATE message = ?, status = 'PENDING', decided_at = NULL";

        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, teamId);
            statement.setLong(2, studentId);
            statement.setString(3, message);
            statement.setString(4, message);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Could not save the join request", e);
        }
    }

    @Override
    public Optional<JoinRequest> findById(long id) {
        return queryOne(SELECT + "WHERE jr.id = ?", statement -> statement.setLong(1, id));
    }

    @Override
    public Optional<JoinRequest> findByTeamAndStudent(long teamId, long studentId) {
        String sql = SELECT + "WHERE jr.team_id = ? AND jr.student_id = ?";
        return queryOne(sql, statement -> {
            statement.setLong(1, teamId);
            statement.setLong(2, studentId);
        });
    }

    @Override
    public Optional<JoinRequest> findOpenForStudentAndProject(long studentId, long projectId) {
        String sql = SELECT
                + "WHERE jr.student_id = ? AND t.project_id = ? "
                + "AND jr.status IN ('PENDING', 'APPROVED') "
                + "ORDER BY jr.created_at DESC LIMIT 1";
        return queryOne(sql, statement -> {
            statement.setLong(1, studentId);
            statement.setLong(2, projectId);
        });
    }

    @Override
    public List<JoinRequest> findPendingForLeader(long leaderId) {
        String sql = SELECT + "WHERE t.leader_id = ? AND jr.status = 'PENDING' ORDER BY jr.created_at";
        return queryList(sql, statement -> statement.setLong(1, leaderId));
    }

    @Override
    public List<JoinRequest> findForStudent(long studentId) {
        String sql = SELECT + "WHERE jr.student_id = ? ORDER BY jr.created_at DESC";
        return queryList(sql, statement -> statement.setLong(1, studentId));
    }

    @Override
    public boolean setStatus(long requestId, JoinRequest.Status from, JoinRequest.Status to) {
        String sql = "UPDATE join_requests SET status = ?, decided_at = NOW() "
                + "WHERE id = ? AND status = ?";

        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, to.name());
            statement.setLong(2, requestId);
            statement.setString(3, from.name());
            return statement.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DaoException("Could not update the join request", e);
        }
    }

    @Override
    public boolean accept(long requestId, long studentId) {
        // Locks the request, its team and its project until the transaction ends.
        String lockSql = "SELECT jr.team_id, t.project_id, p.max_team_size, "
                + "p.status AS project_status, p.deadline "
                + "FROM join_requests jr "
                + "JOIN teams t ON t.id = jr.team_id "
                + "JOIN projects p ON p.id = t.project_id "
                + "WHERE jr.id = ? AND jr.student_id = ? AND jr.status = 'APPROVED' "
                + "FOR UPDATE";

        try (Connection connection = Db.getConnection()) {
            boolean autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                long teamId;
                long projectId;
                int maxTeamSize;
                String projectStatus;
                Date deadline;

                try (PreparedStatement statement = connection.prepareStatement(lockSql)) {
                    statement.setLong(1, requestId);
                    statement.setLong(2, studentId);
                    try (ResultSet rows = statement.executeQuery()) {
                        if (!rows.next()) {
                            connection.rollback();
                            return false;   // already decided, or not this student's request
                        }
                        teamId = rows.getLong("team_id");
                        projectId = rows.getLong("project_id");
                        maxTeamSize = rows.getInt("max_team_size");
                        projectStatus = rows.getString("project_status");
                        deadline = rows.getDate("deadline");
                    }
                }

                boolean stillJoinable = "OPEN".equals(projectStatus)
                        && !deadline.toLocalDate().isBefore(LocalDate.now());
                if (!stillJoinable) {
                    connection.rollback();
                    return false;
                }

                int members;
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT COUNT(*) FROM team_members WHERE team_id = ?")) {
                    statement.setLong(1, teamId);
                    try (ResultSet rows = statement.executeQuery()) {
                        rows.next();
                        members = rows.getInt(1);
                    }
                }
                if (members >= maxTeamSize) {
                    connection.rollback();
                    return false;
                }

                try (PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO team_members (team_id, student_id, project_id) VALUES (?, ?, ?)")) {
                    statement.setLong(1, teamId);
                    statement.setLong(2, studentId);
                    statement.setLong(3, projectId);
                    statement.executeUpdate();
                }

                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE join_requests SET status = 'ACCEPTED', decided_at = NOW() "
                                + "WHERE id = ? AND status = 'APPROVED'")) {
                    statement.setLong(1, requestId);
                    if (statement.executeUpdate() != 1) {
                        connection.rollback();
                        return false;
                    }
                }

                connection.commit();
                return true;
            } catch (SQLIntegrityConstraintViolationException e) {
                // The unique key on (student_id, project_id) says the student is
                // already a member of another team in this project.
                connection.rollback();
                return false;
            } catch (SQLException e) {
                connection.rollback();
                throw new DaoException("Could not add the student to the team", e);
            } finally {
                connection.setAutoCommit(autoCommit);
            }
        } catch (SQLException e) {
            throw new DaoException("Could not add the student to the team", e);
        }
    }

    /** Runs a list query after letting the caller bind its parameters. */
    private List<JoinRequest> queryList(String sql, ParameterBinder binder) {
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            binder.bind(statement);
            List<JoinRequest> requests = new ArrayList<>();
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    requests.add(map(rows));
                }
            }
            return requests;
        } catch (SQLException e) {
            throw new DaoException("Could not read the join requests", e);
        }
    }

    /** Runs a query that returns zero or one request. */
    private Optional<JoinRequest> queryOne(String sql, ParameterBinder binder) {
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            binder.bind(statement);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(map(rows)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DaoException("Could not read the join request", e);
        }
    }

    /** Copies the current row into a {@link JoinRequest} object. */
    private JoinRequest map(ResultSet rows) throws SQLException {
        JoinRequest request = new JoinRequest();
        request.setId(rows.getLong("id"));
        request.setTeamId(rows.getLong("team_id"));
        request.setTeamName(rows.getString("team_name"));
        request.setProjectId(rows.getLong("project_id"));
        request.setProjectTitle(rows.getString("project_title"));
        request.setStudentId(rows.getLong("student_id"));
        request.setStudentName(rows.getString("student_name"));
        request.setMessage(rows.getString("message"));
        request.setStatus(JoinRequest.Status.valueOf(rows.getString("status")));
        Timestamp createdAt = rows.getTimestamp("created_at");
        if (createdAt != null) {
            request.setCreatedAt(createdAt.toLocalDateTime());
        }
        Timestamp decidedAt = rows.getTimestamp("decided_at");
        if (decidedAt != null) {
            request.setDecidedAt(decidedAt.toLocalDateTime());
        }
        return request;
    }

    /** Small functional interface so queries can bind parameters. */
    @FunctionalInterface
    private interface ParameterBinder {
        void bind(PreparedStatement statement) throws SQLException;
    }
}
