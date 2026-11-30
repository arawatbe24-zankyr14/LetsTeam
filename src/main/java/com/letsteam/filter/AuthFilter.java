package com.letsteam.filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRegistration;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

/**
 * Protects every page that needs a logged-in user.
 *
 * <p>The pages in {@link #PUBLIC_PATHS} plus the CSS/JS files stay open to everyone.
 * A protected page (for example {@code /dashboard}) redirects the visitor to the login
 * page and remembers where they wanted to go. A URL that matches no servlet at all is
 * answered with 404 "Page not found", because there is no page to log in for.</p>
 */
@WebFilter(filterName = "authFilter", urlPatterns = "/*")
public class AuthFilter implements Filter {

    /** Pages that work without a session. */
    private static final Set<String> PUBLIC_PATHS =
            Set.of("/", "/home", "/login", "/register", "/status");

    /** Session attribute that stores the logged-in {@link com.letsteam.model.User}. */
    public static final String CURRENT_USER = "currentUser";

    /** URL patterns of all servlets, read once from the container at startup. */
    private final Set<String> servletPatterns = new HashSet<>();

    @Override
    public void init(FilterConfig filterConfig) {
        for (ServletRegistration registration
                : filterConfig.getServletContext().getServletRegistrations().values()) {
            for (String mapping : registration.getMappings()) {
                servletPatterns.add(mapping.isEmpty() ? "/" : mapping);
            }
        }
    }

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

        // No servlet is mapped to this URL, so the page does not exist for anybody.
        if (!isKnownServletPath(path)) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        // Not logged in: send the visitor to the login page and remember the target,
        // including its query string so the visitor returns to the exact page
        // (for example /teacher/teams?projectId=1).
        String target = path;
        String query = request.getQueryString();
        if (query != null && !query.isEmpty()) {
            target = target + "?" + query;
        }
        String next = URLEncoder.encode(target, StandardCharsets.UTF_8);
        response.sendRedirect(request.getContextPath() + "/login?next=" + next);
    }

    /** True when {@code path} matches a servlet mapping (exact, {@code /prefix/*} or {@code *.ext}). */
    private boolean isKnownServletPath(String path) {
        for (String pattern : servletPatterns) {
            if (pattern.equals(path)) {
                return true;
            }
            if (pattern.endsWith("/*") && path.startsWith(pattern.substring(0, pattern.length() - 1))) {
                return true;
            }
            if (pattern.startsWith("*.") && path.endsWith(pattern.substring(1))) {
                return true;
            }
        }
        return false;
    }
}
