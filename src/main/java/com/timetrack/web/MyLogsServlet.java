package com.timetrack.web;

import com.timetrack.exception.DatabaseException;
import com.timetrack.model.TimeLog;
import com.timetrack.model.User;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/** User: the user's own logs, filtered by date range and task. */
@WebServlet(urlPatterns = {"/app/user/logs"})
public class MyLogsServlet extends BaseServlet {
    private static final String PATH = "/app/user/logs";

    @Override
    protected void show(HttpServletRequest req, HttpServletResponse resp, User user) throws IOException, DatabaseException {
        Filters flt = Filters.parse(req, 30, false);
        List<TimeLog> logs = app(req).logs().search(user.getId(), flt.from, flt.to, flt.task);
        StringBuilder sb = new StringBuilder("<div class=\"card\">").append(FilterForm.render(req, PATH, flt, null, true)).append("</div>")
            .append("<div class=\"card\"><h2>My time logs</h2><div class=\"scroll\"><table><thead><tr><th>Date</th><th>Task</th><th>Start</th><th>End</th><th>Hours</th></tr></thead><tbody>");
        double total = 0;
        for (TimeLog l : logs) {
            total += l.getHours();
            sb.append("<tr><td>").append(l.getLogDate()).append("</td><td>").append(Html.esc(l.getTask())).append("</td><td>").append(l.getStartTime())
              .append("</td><td>").append(l.getEndTime()).append("</td><td>").append(String.format(Locale.ROOT, "%.2f", l.getHours())).append("</td></tr>");
        }
        if (logs.isEmpty()) sb.append("<tr><td colspan=\"5\" class=\"muted\">No logs match these filters.</td></tr>");
        sb.append("</tbody></table></div><p class=\"muted\">").append(logs.size()).append(" logs &middot; ")
          .append(String.format(Locale.ROOT, "%.2f", total)).append(" hours</p></div>");
        Page.render(req, resp, "My logs", PATH, sb.toString());
    }
}
