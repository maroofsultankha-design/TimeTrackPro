package com.timetrack.web;

import com.timetrack.exception.DatabaseException;
import com.timetrack.exception.ValidationException;
import com.timetrack.model.SystemSettings;
import com.timetrack.model.User;
import java.io.IOException;
import java.time.LocalTime;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/** Admin: work hours, break times and the daily target (system configuration). */
@WebServlet(urlPatterns = {"/app/admin/settings"})
public class SettingsServlet extends BaseServlet {
    private static final String PATH = "/app/admin/settings";

    @Override protected boolean acceptsPost() { return true; }

    @Override
    protected void show(HttpServletRequest req, HttpServletResponse resp, User admin) throws IOException, DatabaseException {
        SystemSettings s = app(req).settings().get();
        String body = "<div class=\"card narrow\"><h2>System configuration</h2>"
            + "<p class=\"muted\">These values define the working-day policy. The expected hours per day is the target used by the productivity metrics and charts.</p>"
            + "<form method=\"post\" action=\"" + req.getContextPath() + PATH + "\">" + Page.csrf(req)
            + "<label>Work day starts<input type=\"time\" name=\"workStart\" required value=\"" + Html.esc(Page.val(req, "workStart", s.getWorkStart().toString())) + "\"></label>"
            + "<label>Work day ends<input type=\"time\" name=\"workEnd\" required value=\"" + Html.esc(Page.val(req, "workEnd", s.getWorkEnd().toString())) + "\"></label>"
            + "<label>Expected hours per day<input type=\"number\" name=\"dailyHours\" min=\"1\" max=\"24\" step=\"0.5\" required value=\"" + Html.esc(Page.val(req, "dailyHours", String.valueOf(s.getDailyHours()))) + "\"></label>"
            + "<label>Break starts<input type=\"time\" name=\"breakStart\" required value=\"" + Html.esc(Page.val(req, "breakStart", s.getBreakStart().toString())) + "\"></label>"
            + "<label>Break length (minutes)<input type=\"number\" name=\"breakMinutes\" min=\"0\" max=\"240\" step=\"5\" required value=\"" + Html.esc(Page.val(req, "breakMinutes", String.valueOf(s.getBreakMinutes()))) + "\"></label>"
            + "<button class=\"btn primary\">Save settings</button></form></div>";
        Page.render(req, resp, "Settings", PATH, body);
    }

    @Override
    protected String handle(HttpServletRequest req, User admin) throws ValidationException, DatabaseException {
        SystemSettings s = new SystemSettings();
        s.setWorkStart(timeParam(req, "workStart"));
        s.setWorkEnd(timeParam(req, "workEnd"));
        s.setBreakStart(timeParam(req, "breakStart"));
        try {
            s.setDailyHours(Double.parseDouble(param(req, "dailyHours")));
            s.setBreakMinutes(Integer.parseInt(param(req, "breakMinutes")));
        } catch (NumberFormatException e) {
            throw new ValidationException("Hours and minutes must be numbers.");
        }
        return app(req).settings().save(s);
    }
}
