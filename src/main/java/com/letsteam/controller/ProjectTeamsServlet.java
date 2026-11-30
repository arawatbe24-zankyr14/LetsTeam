package com.letsteam.controller;

import com.letsteam.filter.AuthFilter;
import com.letsteam.model.Project;
import com.letsteam.model.User;
import com.letsteam.service.ProjectService;
import com.letsteam.service.TeamService;
import com.letsteam.service.ValidationException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Optional;

/**
 * Student area for one project: the team list plus the forms to create a team or to
 * request to join one.
 *
 * <p>GET shows the page, POST handles {@code action=create} and {@code action=join}
 * and redirects back, so a refresh does not repeat the submission.</p>
 */
@WebServlet(name = "projectTeamsServlet", urlPatterns = "/teams")
public class ProjectTeamsServlet extends HttpServlet {

    private final TeamService teamService = new TeamService();
    private final ProjectService projectService = new ProjectService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        User user = currentUser(request);
        if (user == null || !user.isStudent()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN,
                    "Only students can open the team page of a project.");
            return;
        }

        long projectId = parseId(request.getParameter("projectId"));
        if (projectId <= 0) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "A project id is required.");
            return;
        }

        Optional<Project> project = projectService.findById(projectId);
        if (project.isEmpty()) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Project not found.");
            return;
        }

        showPage(request, response, user, project.get());
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        User user = currentUser(request);
        if (user == null || !user.isStudent()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN,
                    "Only students can create or join teams.");
            return;
        }

        String action = request.getParameter("action");
        long projectId = parseId(request.getParameter("projectId"));

        try {
            if ("create".equals(action)) {
                teamService.createTeam(user.getId(), projectId, request.getParameter("teamName"));
                response.sendRedirect(request.getContextPath()
                        + "/teams?projectId=" + projectId + "&created=1");
                return;
            }
            if ("join".equals(action)) {
                long teamId = parseId(request.getParameter("teamId"));
                teamService.requestToJoin(user.getId(), teamId, request.getParameter("message"));
                response.sendRedirect(request.getContextPath()
                        + "/teams?projectId=" + projectId + "&requested=1");
                return;
            }
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Unknown action.");
        } catch (ValidationException e) {
            Optional<Project> project = projectService.findById(projectId);
            if (project.isEmpty()) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND, "Project not found.");
                return;
            }
            request.setAttribute("errors", e.getFieldErrors());
            request.setAttribute("formTeamName", request.getParameter("teamName"));
            showPage(request, response, user, project.get());
        }
    }

    /** Loads the project, its teams and the student's own situation and shows the page. */
    private void showPage(HttpServletRequest request, HttpServletResponse response,
                          User user, Project project) throws ServletException, IOException {

        request.setAttribute("project", project);
        request.setAttribute("teams", teamService.findTeams(project.getId()));
        request.setAttribute("myTeam", teamService.teamOf(user.getId(), project.getId()).orElse(null));
        request.setAttribute("myRequest",
                teamService.openRequestOf(user.getId(), project.getId()).orElse(null));
        request.getRequestDispatcher("/WEB-INF/views/teams.jsp").forward(request, response);
    }

    /** The filter already guarantees a logged-in user. */
    private User currentUser(HttpServletRequest request) {
        return (User) request.getSession().getAttribute(AuthFilter.CURRENT_USER);
    }

    /** Reads a positive id from a request parameter, or 0 when it is missing. */
    private long parseId(String raw) {
        try {
            return Long.parseLong(raw == null ? "" : raw.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
