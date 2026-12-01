package com.letsteam.dao;

import com.letsteam.model.Project;
import com.letsteam.util.Db;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of {@link ProjectDao}.
 *
 * <p>The teacher name is read with a JOIN, so the JSP can show who created the
 * project without a second query.</p>
 */
public class JdbcProjectDao implements ProjectDao {

    private static final String SELECT =
            "SELECT p.id, p.teacher_id, u.full_name AS teacher_name, p.title, p.description, "
                    + "p.deadline, p.min_team_size, p.max_team_size, p.status, p.created_at "
                    + "FROM projects p JOIN users u ON u.id = p.teacher_id ";

    @Override
    public long insert(Project project) {
        String sql = "INSERT INTO projects "
                + "(teacher_id, title, description, deadline, min_team_size, max_team_size) "
                + "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setLong(1, project.getTeacherId());
            statement.setString(2, project.getTitle());
            statement.setString(3, project.getDescription());
            statement.setDate(4, Date.valueOf(project.getDeadline()));
            statement.setInt(5, project.getMinTeamSize());
            statement.setInt(6, project.getMaxTeamSize());
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new DaoException("The database did not return a generated project id", null);
                }
                return keys.getLong(1);
            }
        } catch (SQLException e) {
            throw new DaoException("Could not save the project", e);
        }
    }

    @Override
    public List<Project> findByTeacher(long teacherId) {
        String sql = SELECT + "WHERE p.teacher_id = ? ORDER BY p.deadline, p.title";
        return queryList(sql, statement -> statement.setLong(1, teacherId));
    }

    @Override
    public List<Project> findAll() {
        String sql = SELECT + "ORDER BY p.deadline, p.title";
        return queryList(sql, statement -> { });
    }

    @Override
    public Optional<Project> findById(long id) {
        String sql = SELECT + "WHERE p.id = ?";
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(map(rows)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DaoException("Could not look up the project with id " + id, e);
        }
    }

    /** Runs a list query after letting the caller bind its parameters. */
    private List<Project> queryList(String sql, ParameterBinder binder) {
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            binder.bind(statement);
            List<Project> projects = new ArrayList<>();
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    projects.add(map(rows));
                }
            }
            return projects;
        } catch (SQLException e) {
            throw new DaoException("Could not read the projects", e);
        }
    }

    /** Copies the current row into a {@link Project} object. */
    private Project map(ResultSet rows) throws SQLException {
        Project project = new Project();
        project.setId(rows.getLong("id"));
        project.setTeacherId(rows.getLong("teacher_id"));
        project.setTeacherName(rows.getString("teacher_name"));
        project.setTitle(rows.getString("title"));
        project.setDescription(rows.getString("description"));
        project.setDeadline(rows.getDate("deadline").toLocalDate());
        project.setMinTeamSize(rows.getInt("min_team_size"));
        project.setMaxTeamSize(rows.getInt("max_team_size"));
        project.setStatus(rows.getString("status"));
        Timestamp createdAt = rows.getTimestamp("created_at");
        if (createdAt != null) {
            project.setCreatedAt(createdAt.toLocalDateTime());
        }
        return project;
    }

    /** Small functional interface so list queries can bind parameters. */
    @FunctionalInterface
    private interface ParameterBinder {
        void bind(PreparedStatement statement) throws SQLException;
    }
}
