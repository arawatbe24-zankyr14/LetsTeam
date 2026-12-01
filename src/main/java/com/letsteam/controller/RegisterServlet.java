package com.letsteam.controller;

import com.letsteam.dao.DaoException;
import com.letsteam.filter.AuthFilter;
import com.letsteam.model.User;
import com.letsteam.service.AuthService;
import com.letsteam.service.ValidationException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Student registration (GET shows the form, POST creates the account).
 *
 * <p>Only students can register here: {@link AuthService#registerStudent} always
 * creates a {@code STUDENT}. Teacher accounts come from the seed script, which is
 * the rule requested for this project.</p>
 */
@WebServlet(name = "registerServlet", urlPatterns = "/register")
public class RegisterServlet extends HttpServlet {

    private final AuthService authService = new AuthService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        if (request.getSession(false) != null
                && request.getSession(false).getAttribute(AuthFilter.CURRENT_USER) != null) {
            response.sendRedirect(request.getContextPath() + "/dashboard");
            return;
        }
        request.getRequestDispatcher("/WEB-INF/views/register.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String fullName = request.getParameter("fullName");
        String email = request.getParameter("email");
        String password = request.getParameter("password");
        String confirmPassword = request.getParameter("confirmPassword");

        try {
            User created = authService.registerStudent(fullName, email, password, confirmPassword);
            getServletContext().log("New student account created: " + created.getEmail());
            response.sendRedirect(request.getContextPath() + "/login?registered=1");

        } catch (ValidationException e) {
            // Show the form again with the messages next to the invalid fields.
            request.setAttribute("errors", e.getFieldErrors());
            request.setAttribute("fullName", fullName);
            request.setAttribute("email", email);
            request.getRequestDispatcher("/WEB-INF/views/register.jsp").forward(request, response);

        } catch (DaoException e) {
            throw new ServletException("Registration failed because of a database problem", e);
        }
    }
}
