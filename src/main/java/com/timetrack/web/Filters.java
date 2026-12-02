package com.timetrack.web;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import javax.servlet.http.HttpServletRequest;

/** The search parameters shared by the log, report and export pages (date range, task text, user). */
public final class Filters {
    public final LocalDate from;
    public final LocalDate to;
    public final String task;
    /** Chosen user id, or null for "all users". */
    public final Integer userId;

    private Filters(LocalDate from, LocalDate to, String task, Integer userId) {
        this.from = from; this.to = to; this.task = task; this.userId = userId;
    }

    /**
     * Reads from/to/task/userId from the request. Missing or invalid dates fall back to the last
     * {@code defaultDays} days, and a reversed range is swapped, so a bad URL never causes an error.
     */
    public static Filters parse(HttpServletRequest req, int defaultDays, boolean readUser) {
        LocalDate today = LocalDate.now();
        LocalDate to = date(req.getParameter("to"), today);
        LocalDate from = date(req.getParameter("from"), to.minusDays(defaultDays - 1L));
        if (from.isAfter(to)) { LocalDate t = from; from = to; to = t; }
        String task = req.getParameter("task") == null ? "" : req.getParameter("task").trim();
        Integer uid = null;
        if (readUser) {
            try { uid = Integer.valueOf(req.getParameter("userId")); } catch (NumberFormatException ignored) { /* all users */ }
        }
        return new Filters(from, to, task, uid);
    }

    private static LocalDate date(String text, LocalDate fallback) {
        try { return LocalDate.parse(text); } catch (DateTimeParseException | NullPointerException e) { return fallback; }
    }

    /** The filter as a query string (without "?"), used for export links. */
    public String query() {
        StringBuilder sb = new StringBuilder("from=").append(from).append("&to=").append(to);
        if (!task.isEmpty()) sb.append("&task=").append(java.net.URLEncoder.encode(task, java.nio.charset.StandardCharsets.UTF_8));
        if (userId != null) sb.append("&userId=").append(userId);
        return sb.toString();
    }
}
