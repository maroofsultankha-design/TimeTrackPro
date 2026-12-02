package com.timetrack.web;

import com.timetrack.model.User;
import java.util.List;
import javax.servlet.http.HttpServletRequest;

/** The search row (user, date range, task) shared by the log and report pages. Uses GET so results can be bookmarked. */
public final class FilterForm {
    private FilterForm() { }

    public static String render(HttpServletRequest req, String path, Filters f, List<User> users, boolean withExport) {
        StringBuilder sb = new StringBuilder("<form class=\"filters\" method=\"get\" action=\"").append(req.getContextPath()).append(path).append("\">");
        if (users != null) {
            sb.append("<label>User<select name=\"userId\"><option value=\"\">All users</option>");
            for (User u : users) {
                sb.append("<option value=\"").append(u.getId()).append('"').append(f.userId != null && f.userId == u.getId() ? " selected" : "")
                  .append('>').append(Html.esc(u.getName())).append("</option>");
            }
            sb.append("</select></label>");
        }
        sb.append("<label>From<input type=\"date\" name=\"from\" value=\"").append(f.from).append("\"></label>")
          .append("<label>To<input type=\"date\" name=\"to\" value=\"").append(f.to).append("\"></label>")
          .append("<label>Task contains<input name=\"task\" maxlength=\"100\" value=\"").append(Html.esc(f.task)).append("\"></label>")
          .append("<button class=\"btn primary\">Search</button>");
        if (withExport) {
            sb.append("<a class=\"btn\" href=\"").append(req.getContextPath()).append("/app/export.csv?").append(Html.esc(f.query())).append("\">Export CSV</a>");
        }
        return sb.append("</form>").toString();
    }
}
