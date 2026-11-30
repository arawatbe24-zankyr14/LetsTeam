package com.letsteam.controller;

import com.letsteam.filter.AuthFilter;
import com.letsteam.model.Project;
import com.letsteam.model.Team;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Teacher view of one project: every team and its members.
 *
 * <p>The page is read only, so it only handles GET. The project owner check is done by
 * {@link TeamService#findTeamsForTeacher}, which keeps the rule in one place and
 * testable.</p>
 */
@WebServlet(name = "teacherTeamsServlet", urlPatterns = "/teacher/teams")
public class TeacherTeamsServlet extends HttpServlet {

    private final TeamService teamService = new TeamService();
    private final ProjectService projectService = new ProjectService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        User user = currentUser(request);
        if (user == null || !user.isTeacher()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN,
                    "Only teachers can open this page.");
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

        List<Team> teams;
        try {
            teams = teamService.findTeamsForTeacher(user.getId(), projectId);
        } catch (ValidationException e) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN,
                    "Only the teacher who owns this project can see its teams.");
            return;
        }

        // One member list per team, so the JSP can show the names next to each team.
        Map<Long, List<User>> membersByTeam = new HashMap<>();
        for (Team team : teams) {
            membersByTeam.put(team.getId(), teamService.members(team.getId()));
        }

        request.setAttribute("project", project.get());
        request.setAttribute("teams", teams);
        request.setAttribute("membersByTeam", membersByTeam);
        request.getRequestDispatcher("/WEB-INF/views/teacher-teams.jsp").forward(request, response);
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
