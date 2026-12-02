package com.timetrack.web;

import com.timetrack.exception.DatabaseException;
import com.timetrack.exception.ValidationException;
import com.timetrack.model.TimeLog;
import com.timetrack.model.User;
import com.timetrack.util.TimeUtil;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 * User: log hours with a form, or with a timer that lives in the session (start now, stop later).
 * The user id always comes from the session, never from the form, so nobody can log time for someone else.
 */
@WebServlet(urlPatterns = {"/app/user/log"})
public class LogTimeServlet extends BaseServlet {
    private static final String PATH = "/app/user/log";

    @Override protected boolean acceptsPost() { return true; }

    @Override
    protected void show(HttpServletRequest req, HttpServletResponse resp, User user) throws IOException, DatabaseException {
        LocalDate today = LocalDate.now();
        List<TimeLog> logs = app(req).logs().search(user.getId(), today, today, null);
        double hours = logs.stream().mapToDouble(TimeLog::getHours).sum();
        double target = app(req).dailyTarget();
        HttpSession session = req.getSession(false);
        Long started = session == null ? null : (Long) session.getAttribute(Keys.TIMER_START);
        String ctx = req.getContextPath();

        StringBuilder sb = new StringBuilder("<div class=\"two\"><div class=\"card\"><h2>Log work hours</h2><form method=\"post\" action=\"")
            .append(ctx).append(PATH).append("\">").append(Page.csrf(req)).append("<input type=\"hidden\" name=\"action\" value=\"add\">")
            .append("<label>Date<input type=\"date\" name=\"date\" required max=\"").append(today).append("\" value=\"").append(Html.esc(Page.val(req, "date", today.toString()))).append("\"></label>")
            .append("<label>Start time<input type=\"time\" name=\"start\" required value=\"").append(Html.esc(Page.val(req, "start", "09:00"))).append("\"></label>")
            .append("<label>End time<input type=\"time\" name=\"end\" required value=\"").append(Html.esc(Page.val(req, "end", "10:00"))).append("\"></label>")
            .append("<label>Task<input name=\"taskText\" maxlength=\"255\" required value=\"").append(Html.esc(Page.val(req, "taskText", ""))).append("\"></label>")
            .append("<button class=\"btn primary wide\">Save time log</button></form>")
            .append("<h3>Today's progress</h3><progress max=\"100\" value=\"").append((int) Math.min(100, Math.round(hours / target * 100))).append("\"></progress>")
            .append("<p class=\"muted\">").append(String.format(Locale.ROOT, "%.1f h of %.1f h", hours, target)).append("</p></div>");

        sb.append("<div class=\"card\"><h2>Live timer</h2>");
        if (started == null) {
            sb.append("<div class=\"clock\">00:00:00</div><form method=\"post\" action=\"").append(ctx).append(PATH).append("\">").append(Page.csrf(req))
              .append("<input type=\"hidden\" name=\"action\" value=\"timerStart\"><label>Task<input name=\"timerTask\" maxlength=\"255\" required></label>")
              .append("<button class=\"btn accent wide\">Start</button></form>");
        } else {
            long seconds = Math.max(0, (System.currentTimeMillis() - started) / 1000);
            sb.append("<p class=\"muted\">Working on: <b>").append(Html.esc(session.getAttribute(Keys.TIMER_TASK))).append("</b></p>")
              .append("<div class=\"clock\" id=\"clock\" data-start=\"").append(started).append("\">").append(TimeUtil.formatHMS(seconds)).append("</div>")
              .append("<div class=\"row\"><form method=\"post\" action=\"").append(ctx).append(PATH).append("\">").append(Page.csrf(req))
              .append("<input type=\"hidden\" name=\"action\" value=\"timerStop\"><button class=\"btn primary\">Stop &amp; save</button></form>")
              .append("<form method=\"post\" action=\"").append(ctx).append(PATH).append("\" data-confirm=\"Discard this session without saving?\">").append(Page.csrf(req))
              .append("<input type=\"hidden\" name=\"action\" value=\"timerDiscard\"><button class=\"btn danger\">Discard</button></form></div>");
        }
        sb.append("</div></div>");
        Page.render(req, resp, "Log time", PATH, sb.toString());
    }

    @Override
    protected String handle(HttpServletRequest req, User user) throws ValidationException, DatabaseException {
        HttpSession session = req.getSession();
        switch (param(req, "action")) {
            case "timerStart":
                if (session.getAttribute(Keys.TIMER_START) != null) throw new ValidationException("A timer is already running.");
                if (param(req, "timerTask").isEmpty()) throw new ValidationException("Enter the task first.");
                session.setAttribute(Keys.TIMER_START, System.currentTimeMillis());
                session.setAttribute(Keys.TIMER_TASK, param(req, "timerTask"));
                return "Timer started.";
            case "timerDiscard":
                session.removeAttribute(Keys.TIMER_START);
                session.removeAttribute(Keys.TIMER_TASK);
                return "Session discarded.";
            case "timerStop": {
                Long started = (Long) session.getAttribute(Keys.TIMER_START);
                if (started == null) throw new ValidationException("No active timer to stop.");
                LocalDateTime start = LocalDateTime.ofInstant(Instant.ofEpochMilli(started), ZoneId.systemDefault()).truncatedTo(ChronoUnit.MINUTES);
                LocalDateTime end = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);
                if (System.currentTimeMillis() - started < 60_000) {
                    throw new ValidationException("Sessions shorter than one minute are not saved. Keep working, or press Discard.");
                }
                if (!end.toLocalDate().equals(start.toLocalDate())) end = start.toLocalDate().atTime(23, 59);   // crossed midnight
                String message = app(req).logs().addLog(user.getId(), start.toLocalDate(), start.toLocalTime(), end.toLocalTime(),
                        String.valueOf(session.getAttribute(Keys.TIMER_TASK)));
                session.removeAttribute(Keys.TIMER_START);      // only cleared after a successful save
                session.removeAttribute(Keys.TIMER_TASK);
                return message;
            }
            default:
                return app(req).logs().addLog(user.getId(), dateParam(req, "date"), timeParam(req, "start"), timeParam(req, "end"), param(req, "taskText"));
        }
    }
}
