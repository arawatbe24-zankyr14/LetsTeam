package com.letsteam.controller;

import com.letsteam.dao.DaoException;
import com.letsteam.model.Project;
import com.letsteam.service.ProjectService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

/**
 * Student area: browse all projects published by the teachers.
 *
 * <p>Joining a project (creating or joining a team) is added in the next phase.</p>
 */
@WebServlet(name = "studentProjectsServlet", urlPatterns = "/projects")
public class StudentProjectsServlet extends HttpServlet {

    private final ProjectService projectService = new ProjectService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        try {
            List<Project> projects = projectService.findAll();
            request.setAttribute("projects", projects);
            request.getRequestDispatcher("/WEB-INF/views/projects.jsp")
                    .forward(request, response);
        } catch (DaoException e) {
            throw new ServletException("The project list could not be loaded", e);
        }
    }
}
