package com.timetrack.web;

import com.timetrack.exception.DatabaseException;
import com.timetrack.model.TimeLog;
import com.timetrack.model.User;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/** User: productivity metrics and graphs for the last 7, 30 or 90 days. */
@WebServlet(urlPatterns = {"/app/user/productivity"})
public class ProductivityServlet extends BaseServlet {
    private static final String PATH = "/app/user/productivity";

    @Override
    protected void show(HttpServletRequest req, HttpServletResponse resp, User user) throws IOException, DatabaseException {
        int days = intParam(req, "days", 30);
        if (days != 7 && days != 30 && days != 90) days = 30;
        LocalDate to = LocalDate.now();
        LocalDate from = to.minusDays(days - 1L);
        List<TimeLog> logs = app(req).logs().search(user.getId(), from, to, null);
        StringBuilder sb = new StringBuilder("<div class=\"card\"><form class=\"filters\" method=\"get\" action=\"").append(req.getContextPath()).append(PATH)
            .append("\"><label>Period<select name=\"days\">");
        for (int d : new int[]{7, 30, 90}) {
            sb.append("<option value=\"").append(d).append('"').append(d == days ? " selected" : "").append(">Last ").append(d).append(" days</option>");
        }
        sb.append("</select></label><button class=\"btn primary\">Show</button><span class=\"muted\">Productivity = average daily hours compared with the daily target.</span></form></div>")
          .append(ReportHtml.render(app(req).reports(), "Productivity", logs, from, to, app(req).dailyTarget(), false));
        Page.render(req, resp, "Productivity", PATH, sb.toString());
    }
}
