package com.timetrack.web;

import com.timetrack.exception.DatabaseException;
import com.timetrack.exception.ValidationException;
import com.timetrack.model.TimeLog;
import com.timetrack.model.User;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/** Admin: review every user's time logs, add missing ones, adjust or delete wrong ones. */
@WebServlet(urlPatterns = {"/app/admin/logs"})
public class AdminLogsServlet extends BaseServlet {
    private static final String PATH = "/app/admin/logs";

    @Override protected boolean acceptsPost() { return true; }

    @Override
    protected void show(HttpServletRequest req, HttpServletResponse resp, User admin) throws IOException, DatabaseException {
        Filters flt = Filters.parse(req, 30, true);
        List<User> users = app(req).users().listUsers();
        List<TimeLog> logs = app(req).logs().search(flt.userId, flt.from, flt.to, flt.task);
        int editId = intParam(req, "edit", 0);
        TimeLog editing = editId == 0 ? null : logs.stream().filter(l -> l.getId() == editId).findFirst().orElse(null);
        String ctx = req.getContextPath();

        StringBuilder sb = new StringBuilder("<div class=\"card\">")
            .append(FilterForm.render(req, PATH, flt, users, true)).append("</div>");
        double total = 0;
        sb.append("<div class=\"split\"><div class=\"card grow\"><h2>Time logs</h2><div class=\"scroll\"><table><thead><tr>")
          .append("<th>ID</th><th>Date</th><th>User</th><th>Task</th><th>Start</th><th>End</th><th>Hours</th><th></th></tr></thead><tbody>");
        for (TimeLog l : logs) {
            total += l.getHours();
            sb.append("<tr><td>").append(l.getId()).append("</td><td>").append(l.getLogDate()).append("</td><td>").append(Html.esc(l.getUserName()))
              .append("</td><td>").append(Html.esc(l.getTask())).append("</td><td>").append(l.getStartTime()).append("</td><td>").append(l.getEndTime())
              .append("</td><td>").append(String.format(Locale.ROOT, "%.2f", l.getHours()))
              .append("</td><td class=\"actions\"><a class=\"btn small\" href=\"").append(ctx).append(PATH).append('?').append(Html.esc(flt.query())).append("&amp;edit=").append(l.getId()).append("\">Edit</a>")
              .append("<form method=\"post\" action=\"").append(ctx).append(PATH).append('?').append(Html.esc(flt.query()))
              .append("\" data-confirm=\"Delete this log?\">").append(Page.csrf(req))
              .append("<input type=\"hidden\" name=\"action\" value=\"delete\"><input type=\"hidden\" name=\"id\" value=\"").append(l.getId())
              .append("\"><button class=\"btn small danger\">Delete</button></form></td></tr>");
        }
        if (logs.isEmpty()) sb.append("<tr><td colspan=\"8\" class=\"muted\">No logs match these filters.</td></tr>");
        sb.append("</tbody></table></div><p class=\"muted\">").append(logs.size()).append(" logs &middot; ")
          .append(String.format(Locale.ROOT, "%.2f", total)).append(" hours in total</p></div>");

        boolean edit = editing != null;
        sb.append("<div class=\"card side\"><h2>").append(edit ? "Adjust log" : "Add log").append("</h2><form method=\"post\" action=\"")
          .append(ctx).append(PATH).append('?').append(Html.esc(flt.query())).append("\">").append(Page.csrf(req))
          .append("<input type=\"hidden\" name=\"action\" value=\"save\"><input type=\"hidden\" name=\"id\" value=\"").append(edit ? editing.getId() : "").append("\">")
          .append("<label>User<select name=\"logUser\">");
        String chosen = Page.val(req, "logUser", edit ? String.valueOf(editing.getUserId()) : "");
        for (User u : users) {
            sb.append("<option value=\"").append(u.getId()).append('"').append(String.valueOf(u.getId()).equals(chosen) ? " selected" : "")
              .append('>').append(Html.esc(u.getName())).append("</option>");
        }
        sb.append("</select></label>")
          .append("<label>Date<input type=\"date\" name=\"date\" required max=\"").append(LocalDate.now()).append("\" value=\"")
          .append(Html.esc(Page.val(req, "date", edit ? editing.getLogDate().toString() : LocalDate.now().toString()))).append("\"></label>")
          .append("<label>Start<input type=\"time\" name=\"start\" required value=\"").append(Html.esc(Page.val(req, "start", edit ? editing.getStartTime().toString() : "09:00"))).append("\"></label>")
          .append("<label>End<input type=\"time\" name=\"end\" required value=\"").append(Html.esc(Page.val(req, "end", edit ? editing.getEndTime().toString() : "10:00"))).append("\"></label>")
          .append("<label>Task<input name=\"taskText\" maxlength=\"255\" required value=\"").append(Html.esc(Page.val(req, "taskText", edit ? editing.getTask() : ""))).append("\"></label>")
          .append("<div class=\"row\"><button class=\"btn primary\">").append(edit ? "Save changes" : "Add log").append("</button>")
          .append(edit ? "<a class=\"btn\" href=\"" + ctx + PATH + "?" + Html.esc(flt.query()) + "\">Cancel</a>" : "").append("</div></form></div></div>");
        Page.render(req, resp, "Time logs", PATH, sb.toString());
    }

    @Override
    protected String handle(HttpServletRequest req, User admin) throws ValidationException, DatabaseException {
        if ("delete".equals(param(req, "action"))) return app(req).logs().deleteLog(intParam(req, "id", -1));
        int userId = intParam(req, "logUser", -1);
        if (userId < 0) throw new ValidationException("Please choose a user.");
        LocalDate date = dateParam(req, "date");
        int id = intParam(req, "id", 0);
        return id == 0
            ? app(req).logs().addLog(userId, date, timeParam(req, "start"), timeParam(req, "end"), param(req, "taskText"))
            : app(req).logs().updateLog(id, userId, date, timeParam(req, "start"), timeParam(req, "end"), param(req, "taskText"));
    }

    @Override
    protected String redirectTarget(HttpServletRequest req) {
        String q = req.getQueryString();       // keep the filters but drop "edit"
        String cleaned = q == null ? "" : q.replaceAll("(^|&)edit=[^&]*", "").replaceFirst("^&", "");
        return req.getContextPath() + PATH + (cleaned.isEmpty() ? "" : "?" + cleaned);
    }
}
