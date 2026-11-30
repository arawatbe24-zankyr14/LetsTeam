package com.letsteam.filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Set;

/**
 * Protects every page that needs a logged-in user.
 *
 * <p>The pages in {@link #PUBLIC_PATHS} plus the CSS/JS files stay open to everyone.
 * Anything else (for example {@code /dashboard}) redirects to the login page and
 * remembers where the visitor wanted to go.</p>
 */
@WebFilter(filterName = "authFilter", urlPatterns = "/*")
public class AuthFilter implements Filter {

    /** Pages that work without a session. */
    private static final Set<String> PUBLIC_PATHS =
            Set.of("/", "/home", "/login", "/register", "/status");

    /** Session attribute that stores the logged-in {@link com.letsteam.model.User}. */
    public static final String CURRENT_USER = "currentUser";

    @Override
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse,
                         FilterChain chain) throws IOException, ServletException {

        HttpServletRequest request = (HttpServletRequest) servletRequest;
        HttpServletResponse response = (HttpServletResponse) servletResponse;

        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (path.isEmpty()) {
            path = "/";
        }

        boolean isPublic = PUBLIC_PATHS.contains(path)
                || path.startsWith("/css/")
                || path.startsWith("/js/")
                || path.equals("/favicon.ico");

        HttpSession session = request.getSession(false);
        boolean loggedIn = session != null && session.getAttribute(CURRENT_USER) != null;

        if (isPublic || loggedIn) {
            chain.doFilter(request, response);
            return;
        }

        // Not logged in: send the visitor to the login page and remember the target.
        String next = URLEncoder.encode(path, StandardCharsets.UTF_8);
        response.sendRedirect(request.getContextPath() + "/login?next=" + next);
    }
}
