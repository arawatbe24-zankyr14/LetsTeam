package com.letsteam.controller;

import com.letsteam.util.Db;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Diagnostic page that proves the web application can talk to the MySQL /
 * MariaDB database. It shows the JDBC URL, the database version and the
 * number of rows in every table of the schema.
 *
 * <p>It is read-only and only counts rows, so it is safe to keep during
 * development and demonstrations.</p>
 */
@WebServlet(name = "dbStatusServlet", urlPatterns = "/status")
public class DbStatusServlet extends HttpServlet {

    /** Tables created by db/schema.sql, in dependency order. */
    private static final String[] TABLES = {
            "users", "projects", "teams", "team_members",
            "join_requests", "invitations", "allocation_runs"
    };

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        Map<String, Long> rowCounts = new LinkedHashMap<>();
        String databaseInfo = null;
        String error = null;

        try (Connection connection = Db.getConnection()) {
            databaseInfo = connection.getMetaData().getDatabaseProductName()
                    + " " + connection.getMetaData().getDatabaseProductVersion();

            for (String table : TABLES) {
                rowCounts.put(table, countRows(connection, table));
            }
        } catch (SQLException e) {
            error = e.getMessage();
        }

        request.setAttribute("dbUrl", Db.getUrl());
        request.setAttribute("databaseInfo", databaseInfo);
        request.setAttribute("rowCounts", rowCounts);
        request.setAttribute("error", error);
        request.getRequestDispatcher("/WEB-INF/views/status.jsp").forward(request, response);
    }

    private long countRows(Connection connection, String table) throws SQLException {
        // The table name comes from the fixed TABLES array above, never from user input.
        String sql = "SELECT COUNT(*) FROM " + table;
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            return resultSet.next() ? resultSet.getLong(1) : 0L;
        }
    }
}
