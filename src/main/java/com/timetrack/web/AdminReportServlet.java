package com.timetrack.web;

import com.timetrack.exception.DatabaseException;
import com.timetrack.model.TimeLog;
import com.timetrack.model.User;
import java.io.IOException;
import java.util.List;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/** Admin: report for one user or for everybody, with charts, a detailed text report and CSV export. */
@WebServlet(urlPatterns = {"/app/admin/reports"})
public class AdminReportServlet extends BaseServlet {
    private static final String PATH = "/app/admin/reports";

    @Override
    protected void show(HttpServletRequest req, HttpServletResponse resp, User admin) throws IOException, DatabaseException {
        Filters flt = Filters.parse(req, 30, true);
        List<User> users = app(req).users().listUsers();
        List<TimeLog> logs = app(req).logs().search(flt.userId, flt.from, flt.to, flt.task);
        String who = users.stream().filter(u -> flt.userId != null && u.getId() == flt.userId).map(User::getName).findFirst().orElse("All users");
        String body = "<div class=\"card\">" + FilterForm.render(req, PATH, flt, users, true) + "</div>"
            + ReportHtml.render(app(req).reports(), "Time report - " + who, logs, flt.from, flt.to, app(req).dailyTarget(), true);
        Page.render(req, resp, "Reports", PATH, body);
    }
}
