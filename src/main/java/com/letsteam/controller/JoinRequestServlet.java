package com.letsteam.controller;

import com.letsteam.filter.AuthFilter;
import com.letsteam.model.User;
import com.letsteam.service.TeamService;
import com.letsteam.service.ValidationException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Handles the four decisions of the membership workflow:
 * {@code approve} / {@code reject} (team leader) and {@code accept} / {@code decline}
 * (the student who was approved).
 *
 * <p>All four change data, so they are POST only and redirect back to "My team".</p>
 */
@WebServlet(name = "joinRequestServlet", urlPatterns = "/requests")
public class JoinRequestServlet extends HttpServlet {

    private final TeamService teamService = new TeamService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        User user = currentUser(request);
        if (user == null || !user.isStudent()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN,
                    "Only students can decide on join requests.");
            return;
        }

        String action = request.getParameter("action");
        long requestId = parseId(request.getParameter("requestId"));

        try {
            if ("approve".equals(action)) {
                teamService.approve(user.getId(), requestId);
                redirect(response, request, "done=approved");
            } else if ("reject".equals(action)) {
                teamService.reject(user.getId(), requestId);
                redirect(response, request, "done=rejected");
            } else if ("accept".equals(action)) {
                teamService.accept(user.getId(), requestId);
                redirect(response, request, "done=accepted");
            } else if ("decline".equals(action)) {
                teamService.decline(user.getId(), requestId);
                redirect(response, request, "done=declined");
            } else {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Unknown action.");
            }
        } catch (ValidationException e) {
            String message = e.getFieldErrors().values().iterator().next();
            redirect(response, request, "error=" + URLEncoder.encode(message, StandardCharsets.UTF_8));
        }
    }

    /** Redirects to "My team" with a short result in the query string. */
    private void redirect(HttpServletResponse response, HttpServletRequest request, String query)
            throws IOException {
        response.sendRedirect(request.getContextPath() + "/my-team?" + query);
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
