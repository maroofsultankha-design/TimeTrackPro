package com.timetrack.web;

import com.timetrack.exception.AuthenticationException;
import com.timetrack.exception.DatabaseException;
import com.timetrack.model.User;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;

/** Sign-in page. Creates a fresh session (no session fixation) and an anti-forgery token on success. */
@WebServlet(urlPatterns = {"/login"})
public class LoginServlet extends HttpServlet {
    private static final Logger LOG = Logger.getLogger(LoginServlet.class.getName());
    private static final int MAX_FAILURES = 5;
    private static final long WINDOW_MS = 5 * 60 * 1000L;
    private static final SecureRandom RANDOM = new SecureRandom();
    /** Failed attempts per client address: {count, time of first failure}. */
    private static final ConcurrentHashMap<String, long[]> FAILURES = new ConcurrentHashMap<>();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User user = BaseServlet.currentUser(req);
        if (user != null) {                                 // already signed in
            resp.sendRedirect(req.getContextPath() + HomeServlet.homeFor(user));
            return;
        }
        draw(req, resp, null, "");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String email = req.getParameter("email") == null ? "" : req.getParameter("email").trim();
        String client = req.getRemoteAddr();
        if (isBlocked(client)) {
            resp.setStatus(429);
            draw(req, resp, "Too many failed attempts. Please wait a few minutes and try again.", email);
            return;
        }
        try {
            User user = ((com.timetrack.AppContext) req.getServletContext().getAttribute(Keys.APP))
                    .auth().login(email, req.getParameter("password"));
            FAILURES.remove(client);
            HttpSession old = req.getSession(false);
            if (old != null) old.invalidate();              // new session id after login
            HttpSession session = req.getSession(true);
            session.setMaxInactiveInterval(30 * 60);
            session.setAttribute(Keys.USER, user);
            byte[] token = new byte[24];
            RANDOM.nextBytes(token);
            session.setAttribute(Keys.CSRF, Base64.getUrlEncoder().withoutPadding().encodeToString(token));
            resp.sendRedirect(req.getContextPath() + HomeServlet.homeFor(user));
        } catch (AuthenticationException e) {
            registerFailure(client);
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            draw(req, resp, e.getMessage(), email);
        } catch (DatabaseException e) {
            LOG.log(Level.SEVERE, "Login failed: database problem", e);
            resp.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            draw(req, resp, "The database is not reachable right now. Please try again later.", email);
        }
    }

    private static void draw(HttpServletRequest req, HttpServletResponse resp, String error, String email) throws IOException {
        String body = "<div class=\"login card\"><h1>TimeTrack Pro</h1><p class=\"muted\">Track your hours. Understand your time.</p>"
            + (error == null ? "" : "<div class=\"flash err\" role=\"alert\">" + Html.esc(error) + "</div>")
            + "<form method=\"post\" action=\"" + req.getContextPath() + "/login\" autocomplete=\"on\">"
            + "<label>E-mail<input type=\"email\" name=\"email\" required autofocus value=\"" + Html.esc(email) + "\"></label>"
            + "<label>Password<input type=\"password\" name=\"password\" required></label>"
            + "<button class=\"btn primary wide\">Sign in</button></form>"
            + "<p class=\"muted small\">Accounts are created by an administrator.</p></div>";
        Page.render(req, resp, "Sign in", null, body);
    }

    private static boolean isBlocked(String client) {
        long[] f = FAILURES.get(client);
        if (f == null) return false;
        if (System.currentTimeMillis() - f[1] > WINDOW_MS) { FAILURES.remove(client); return false; }
        return f[0] >= MAX_FAILURES;
    }

    private static void registerFailure(String client) {
        FAILURES.merge(client, new long[]{1, System.currentTimeMillis()}, (old, fresh) -> { old[0]++; return old; });
    }

    /** For tests: forget all failed attempts. */
    static void resetThrottle() { FAILURES.clear(); }
}
