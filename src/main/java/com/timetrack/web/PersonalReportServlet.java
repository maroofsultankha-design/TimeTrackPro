package com.timetrack.web;

import com.timetrack.exception.DatabaseException;
import com.timetrack.model.TimeLog;
import com.timetrack.model.User;
import java.io.IOException;
import java.util.List;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/** User: personal report for chosen parameters (date range and task), with CSV export. */
@WebServlet(urlPatterns = {"/app/user/report"})
public class PersonalReportServlet extends BaseServlet {
    private static final String PATH = "/app/user/report";

    @Override
    protected void show(HttpServletRequest req, HttpServletResponse resp, User user) throws IOException, DatabaseException {
        Filters flt = Filters.parse(req, 30, false);
        List<TimeLog> logs = app(req).logs().search(user.getId(), flt.from, flt.to, flt.task);
        String body = "<div class=\"card\">" + FilterForm.render(req, PATH, flt, null, true) + "</div>"
            + ReportHtml.render(app(req).reports(), "Personal report - " + user.getName(), logs, flt.from, flt.to, app(req).dailyTarget(), true);
        Page.render(req, resp, "My report", PATH, body);
    }
}
