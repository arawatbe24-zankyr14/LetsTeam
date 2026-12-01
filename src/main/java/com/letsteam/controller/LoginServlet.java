package com.letsteam.controller;

import com.letsteam.dao.DaoException;
import com.letsteam.filter.AuthFilter;
import com.letsteam.model.User;
import com.letsteam.service.AuthService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Optional;

/**
 * Login form and authentication (GET shows the form, POST checks the credentials).
 *
 * <p>Teachers and students use the same form; the role stored in the database decides
 * what the user can do afterwards.</p>
 */
@WebServlet(name = "loginServlet", urlPatterns = "/login")
public class LoginServlet extends HttpServlet {

    private final AuthService authService = new AuthService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        if (request.getSession(false) != null
                && request.getSession(false).getAttribute(AuthFilter.CURRENT_USER) != null) {
            response.sendRedirect(request.getContextPath() + "/dashboard");
            return;
        }
        request.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String email = request.getParameter("email");
        String password = request.getParameter("password");

        try {
            Optional<User> account = authService.login(email, password);

            if (account.isEmpty()) {
                // Deliberately the same message for unknown email and wrong password.
                request.setAttribute("error", "The email address or password is incorrect.");
                request.setAttribute("email", email);
                request.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(request, response);
                return;
            }

            // Session fixation protection: throw away any old session id and start a new one.
            HttpSession oldSession = request.getSession(false);
            if (oldSession != null) {
                oldSession.invalidate();
            }
            HttpSession session = request.getSession(true);
            session.setAttribute(AuthFilter.CURRENT_USER, account.get());

            response.sendRedirect(request.getContextPath() + safeNext(request.getParameter("next")));

        } catch (DaoException e) {
            throw new ServletException("Login failed because of a database problem", e);
        }
    }

    /**
     * Only allow redirects to pages inside this application.
     * Without this check {@code ?next=https://evil.example} would be an open redirect.
     */
    private String safeNext(String next) {
        if (next == null) {
            return "/dashboard";
        }
        String target = next.trim();
        boolean internal = target.startsWith("/")
                && !target.startsWith("//")
                && !target.contains("\\")
                && !target.contains(":");
        return internal ? target : "/dashboard";
    }
}
