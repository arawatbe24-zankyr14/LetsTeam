package com.letsteam.controller;

import com.letsteam.dao.DaoException;
import com.letsteam.filter.AuthFilter;
import com.letsteam.model.AllocationResult;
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
import java.util.List;

/**
 * Teacher area: the list of the teacher's own projects plus the form to create one.
 *
 * <p>GET shows both on the same page; POST creates the project and redirects back
 * to the list, so refreshing the page does not submit the form twice. A second POST
 * action ({@code action=allocate}) runs the random allocation of the unassigned
 * students for one of the teacher's own projects.</p>
 */
@WebServlet(name = "teacherProjectsServlet", urlPatterns = "/teacher/projects")
public class TeacherProjectsServlet extends HttpServlet {

    private final ProjectService projectService = new ProjectService();
    private final TeamService teamService = new TeamService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        User user = currentUser(request);
        if (!user.isTeacher()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN,
                    "Only teachers can open this page.");
            return;
        }

        showPage(request, response, user);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        User user = currentUser(request);
        if (!user.isTeacher()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN,
                    "Only teachers can create projects.");
            return;
        }

        if ("allocate".equals(request.getParameter("action"))) {
            allocate(request, response, user);
            return;
        }

        String title = request.getParameter("title");
        String description = request.getParameter("description");
        String deadline = request.getParameter("deadline");
        String minTeamSize = request.getParameter("minTeamSize");
        String maxTeamSize = request.getParameter("maxTeamSize");

        try {
            Project created = projectService.create(
                    user.getId(), title, description, deadline, minTeamSize, maxTeamSize);

            getServletContext().log("Project created: " + created.getTitle()
                    + " by teacher " + user.getEmail());
            response.sendRedirect(request.getContextPath() + "/teacher/projects?created=1");

        } catch (ValidationException e) {
            // Show the form again with the messages and the values the teacher typed.
            request.setAttribute("errors", e.getFieldErrors());
            request.setAttribute("title", title);
            request.setAttribute("description", description);
            request.setAttribute("deadline", deadline);
            request.setAttribute("minTeamSize", minTeamSize);
            request.setAttribute("maxTeamSize", maxTeamSize);
            showPage(request, response, user);

        } catch (DaoException e) {
            throw new ServletException("The project could not be saved because of a database problem", e);
        }
    }

    /**
     * Runs the random allocation for one of the teacher's projects and redirects back
     * to the list with the counts, so a refresh does not allocate a second time.
     */
    private void allocate(HttpServletRequest request, HttpServletResponse response, User user)
            throws ServletException, IOException {

        long projectId;
        try {
            projectId = Long.parseLong(request.getParameter("projectId"));
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Unknown project.");
            return;
        }

        try {
            AllocationResult result = teamService.allocateRandomly(user.getId(), projectId);

            getServletContext().log("Random allocation for project " + projectId + " by "
                    + user.getEmail() + ": " + result.getStudentsAllocated() + " students placed, "
                    + result.getTeamsCreated() + " new teams, "
                    + result.getStudentsUnassigned() + " unassigned");

            response.sendRedirect(request.getContextPath() + "/teacher/projects"
                    + "?allocated=" + result.getStudentsAllocated()
                    + "&teams=" + result.getTeamsCreated()
                    + "&unassigned=" + result.getStudentsUnassigned());

        } catch (ValidationException e) {
            // For example: the project is closed, or it belongs to another teacher.
            request.setAttribute("allocationError",
                    e.getFieldErrors().values().iterator().next());
            showPage(request, response, user);

        } catch (DaoException e) {
            throw new ServletException("The random allocation could not be saved", e);
        }
    }

    /** Loads the teacher's projects and forwards to the view. */
    private void showPage(HttpServletRequest request, HttpServletResponse response, User user)
            throws ServletException, IOException {

        List<Project> projects = projectService.findForTeacher(user.getId());
        request.setAttribute("projects", projects);
        request.getRequestDispatcher("/WEB-INF/views/teacher-projects.jsp")
                .forward(request, response);
    }

    /** The filter already guarantees a logged-in user. */
    private User currentUser(HttpServletRequest request) {
        return (User) request.getSession().getAttribute(AuthFilter.CURRENT_USER);
    }
}
