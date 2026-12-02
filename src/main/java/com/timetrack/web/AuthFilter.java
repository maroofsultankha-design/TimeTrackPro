package com.timetrack.web;

import com.timetrack.model.User;
import java.io.IOException;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import javax.servlet.*;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.*;

/**
 * The gatekeeper. For every protected URL it checks, in this order:
 * 1. someone is signed in (otherwise: redirect to the login page, or 401 for /api),
 * 2. the area matches the role (/app/admin/* is for admins only),
 * 3. every POST carries the anti-forgery token of the session (CSRF protection).
 */
@WebFilter(urlPatterns = {"/app/*", "/api/*", "/logout"})
public class AuthFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        String path = req.getRequestURI().substring(req.getContextPath().length());
        boolean api = path.startsWith("/api/");

        HttpSession session = req.getSession(false);
        User user = session == null ? null : (User) session.getAttribute(Keys.USER);
        if (user == null) {
            if (api) {
                resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                resp.setContentType("application/json;charset=UTF-8");
                resp.getWriter().write("{\"error\":\"Sign in first\"}");
            } else {
                resp.sendRedirect(req.getContextPath() + "/login");
            }
            return;
        }
        if (path.startsWith("/app/admin/") && !user.isAdmin()) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Administrators only");
            return;
        }
        if (path.startsWith("/app/user/") && user.isAdmin()) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "These pages are for users; admins use the admin pages");
            return;
        }
        if ("POST".equals(req.getMethod()) && !validToken(session, req.getParameter("_csrf"))) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Invalid or missing security token. Reload the page and try again.");
            return;
        }
        resp.setHeader("Cache-Control", "no-store");      // private pages must not be cached
        chain.doFilter(request, response);
    }

    private static boolean validToken(HttpSession session, String sent) {
        Object expected = session.getAttribute(Keys.CSRF);
        if (expected == null || sent == null) return false;
        // constant-time comparison
        return MessageDigest.isEqual(String.valueOf(expected).getBytes(StandardCharsets.UTF_8), sent.getBytes(StandardCharsets.UTF_8));
    }
}
