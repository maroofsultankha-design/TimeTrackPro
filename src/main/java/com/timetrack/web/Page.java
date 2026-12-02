package com.timetrack.web;

import com.timetrack.model.User;
import java.io.IOException;
import java.io.PrintWriter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/** The one HTML layout shared by every page: header, navigation, flash message and footer. */
public final class Page {
    private static final String[][] ADMIN_NAV = {
        {"/app/admin/users", "Users"}, {"/app/admin/logs", "Time logs"},
        {"/app/admin/reports", "Reports"}, {"/app/admin/settings", "Settings"}};
    private static final String[][] USER_NAV = {
        {"/app/user/log", "Log time"}, {"/app/user/logs", "My logs"},
        {"/app/user/productivity", "Productivity"}, {"/app/user/report", "My report"}};

    private Page() { }

    /**
     * Writes a complete page.
     * @param active the path of the navigation item to highlight (or null)
     * @param body   trusted HTML built by the servlet (all user data already escaped)
     */
    public static void render(HttpServletRequest req, HttpServletResponse resp, String title, String active, String body)
            throws IOException {
        resp.setContentType("text/html;charset=UTF-8");
        String ctx = req.getContextPath();
        HttpSession session = req.getSession(false);
        User user = session == null ? null : (User) session.getAttribute(Keys.USER);

        StringBuilder sb = new StringBuilder(body.length() + 2048);
        sb.append("<!DOCTYPE html>\n<html lang=\"en\"><head><meta charset=\"utf-8\">")
          .append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">")
          .append("<title>").append(Html.esc(title)).append(" - TimeTrack Pro</title>")
          .append("<link rel=\"stylesheet\" href=\"").append(ctx).append("/css/style.css\">")
          .append("<script src=\"").append(ctx).append("/js/app.js\" defer></script></head><body>");

        sb.append("<header class=\"top\"><div class=\"brand\">TimeTrack Pro</div>");
        if (user != null) {
            sb.append("<div class=\"who\">").append(Html.esc(user.getName())).append(" (").append(Html.esc(user.getRole()))
              .append(")</div><form method=\"post\" action=\"").append(ctx).append("/logout\">")
              .append(csrf(req)).append("<button class=\"btn ghost\">Log out</button></form>");
        }
        sb.append("</header>");

        if (user != null) {
            sb.append("<nav class=\"tabs\" aria-label=\"Main\">");
            for (String[] item : user.isAdmin() ? ADMIN_NAV : USER_NAV) {
                sb.append("<a href=\"").append(ctx).append(item[0]).append('"')
                  .append(item[0].equals(active) ? " class=\"on\" aria-current=\"page\"" : "").append('>')
                  .append(item[1]).append("</a>");
            }
            sb.append("</nav>");
        }

        sb.append("<main>");
        if (session != null && session.getAttribute(Keys.FLASH_TEXT) != null) {
            String type = String.valueOf(session.getAttribute(Keys.FLASH_TYPE));
            sb.append("<div class=\"flash ").append("ok".equals(type) ? "ok" : "err").append("\" role=\"status\">")
              .append(Html.esc(session.getAttribute(Keys.FLASH_TEXT))).append("</div>");
            session.removeAttribute(Keys.FLASH_TEXT);
            session.removeAttribute(Keys.FLASH_TYPE);
        }
        sb.append(body).append("</main><footer>TimeTrack Pro &middot; Review 2 &middot; Servlets + JDBC + MySQL</footer></body></html>");

        PrintWriter out = resp.getWriter();
        out.write(sb.toString());
        out.flush();
    }

    /** Hidden anti-forgery field that every POST form must contain. */
    public static String csrf(HttpServletRequest req) {
        HttpSession s = req.getSession(false);
        Object token = s == null ? null : s.getAttribute(Keys.CSRF);
        return "<input type=\"hidden\" name=\"_csrf\" value=\"" + Html.esc(token) + "\">";
    }

    /** Value of a form field: what the user typed before an error, otherwise the given default. */
    @SuppressWarnings("unchecked")
    public static String val(HttpServletRequest req, String name, String fallback) {
        Object form = req.getAttribute(Keys.FORM);
        if (form instanceof java.util.Map) {
            String v = ((java.util.Map<String, String>) form).get(name);
            if (v != null) return v;
        }
        return fallback == null ? "" : fallback;
    }
}
