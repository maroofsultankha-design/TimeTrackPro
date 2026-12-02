package com.timetrack.web;

import com.timetrack.AppContext;
import com.timetrack.exception.DatabaseException;
import com.timetrack.exception.ValidationException;
import com.timetrack.model.User;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 * Parent of every page servlet (inheritance + template method).
 * Sub-classes only implement {@link #show} for GET and, when they accept forms, {@link #handle} for POST.
 * This class takes care of the shared work: session user, flash messages, error handling and
 * the Post-Redirect-Get pattern.
 */
public abstract class BaseServlet extends HttpServlet {
    private static final Logger LOG = Logger.getLogger(BaseServlet.class.getName());

    /** Draws the page. */
    protected abstract void show(HttpServletRequest req, HttpServletResponse resp, User user)
            throws ServletException, IOException, DatabaseException;

    /** Processes a submitted form and returns the confirmation message. Default: POST not allowed. */
    protected String handle(HttpServletRequest req, User user) throws ValidationException, DatabaseException {
        throw new UnsupportedOperationException();
    }

    /** Whether this servlet accepts POST requests. */
    protected boolean acceptsPost() { return false; }

    // ---------- GET ----------
    @Override
    protected final void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session != null && session.getAttribute(Keys.FORM) != null) {   // re-fill the form after an error
            req.setAttribute(Keys.FORM, session.getAttribute(Keys.FORM));
            session.removeAttribute(Keys.FORM);
        }
        try {
            show(req, resp, currentUser(req));
        } catch (DatabaseException e) {
            LOG.log(Level.SEVERE, "Database problem on " + req.getRequestURI(), e);
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            Page.render(req, resp, "Database problem", null,
                    "<div class=\"card\"><h2>Database problem</h2><p>The database could not be reached. "
                    + "Please try again in a moment or tell the administrator.</p></div>");
        }
    }

    // ---------- POST (Post-Redirect-Get) ----------
    @Override
    protected final void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!acceptsPost()) {
            resp.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        HttpSession session = req.getSession();
        try {
            String message = handle(req, currentUser(req));
            flash(session, "ok", message);
        } catch (ValidationException e) {
            flash(session, "err", e.getMessage());
            rememberForm(req, session);
        } catch (DatabaseException e) {
            LOG.log(Level.SEVERE, "Database problem on " + req.getRequestURI(), e);
            flash(session, "err", "A database problem occurred. Nothing was saved.");
        }
        resp.sendRedirect(resp.encodeRedirectURL(redirectTarget(req)));
    }

    /** Where to go after a POST. Default: the same page with the same query string. */
    protected String redirectTarget(HttpServletRequest req) {
        String q = req.getQueryString();
        return req.getRequestURI() + (q == null ? "" : "?" + q);
    }

    // ---------- helpers for sub-classes ----------
    protected static AppContext app(HttpServletRequest req) {
        return (AppContext) req.getServletContext().getAttribute(Keys.APP);
    }

    protected static User currentUser(HttpServletRequest req) {
        HttpSession s = req.getSession(false);
        return s == null ? null : (User) s.getAttribute(Keys.USER);
    }

    protected static void flash(HttpSession session, String type, String text) {
        session.setAttribute(Keys.FLASH_TYPE, type);
        session.setAttribute(Keys.FLASH_TEXT, text);
    }

    private static void rememberForm(HttpServletRequest req, HttpSession session) {
        Map<String, String> form = new HashMap<>();
        for (Map.Entry<String, String[]> e : req.getParameterMap().entrySet()) {
            if (!e.getKey().startsWith("_") && !e.getKey().toLowerCase().contains("password") && e.getValue().length > 0) {
                form.put(e.getKey(), e.getValue()[0]);
            }
        }
        session.setAttribute(Keys.FORM, form);
    }

    protected static String param(HttpServletRequest req, String name) {
        String v = req.getParameter(name);
        return v == null ? "" : v.trim();
    }

    protected static int intParam(HttpServletRequest req, String name, int fallback) {
        try {
            return Integer.parseInt(param(req, name));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    protected static LocalDate dateParam(HttpServletRequest req, String name) throws ValidationException {
        try {
            return LocalDate.parse(param(req, name));
        } catch (DateTimeParseException e) {
            throw new ValidationException("Please enter a valid date.");
        }
    }

    protected static LocalTime timeParam(HttpServletRequest req, String name) throws ValidationException {
        try {
            return LocalTime.parse(param(req, name)).withSecond(0).withNano(0);
        } catch (DateTimeParseException e) {
            throw new ValidationException("Please enter a valid time (HH:MM).");
        }
    }
}
