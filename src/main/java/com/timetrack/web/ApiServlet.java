package com.timetrack.web;

import com.timetrack.exception.DatabaseException;
import com.timetrack.model.TimeLog;
import com.timetrack.model.User;
import com.timetrack.service.ReportService;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * Small JSON API: GET /api/summary?from=2026-01-01&to=2026-01-31 returns the totals and the chart data.
 * Admins may add &userId=N; everyone else always gets their own numbers.
 */
@WebServlet(urlPatterns = {"/api/summary"})
public class ApiServlet extends HttpServlet {
    private static final Logger LOG = Logger.getLogger(ApiServlet.class.getName());

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User user = BaseServlet.currentUser(req);
        Filters flt = Filters.parse(req, 30, user.isAdmin());
        Integer userId = user.isAdmin() ? flt.userId : Integer.valueOf(user.getId());
        resp.setContentType("application/json;charset=UTF-8");
        try {
            ReportService rs = BaseServlet.app(req).reports();
            List<TimeLog> logs = BaseServlet.app(req).logs().search(userId, flt.from, flt.to, flt.task);
            ReportService.Summary s = rs.summarize(logs, BaseServlet.app(req).dailyTarget());
            PrintWriter out = resp.getWriter();
            out.print(String.format(Locale.ROOT,
                "{\"from\":\"%s\",\"to\":\"%s\",\"totalHours\":%.2f,\"daysWorked\":%d,\"logCount\":%d,\"avgHoursPerDay\":%.2f,\"productivityPercent\":%.2f,",
                flt.from, flt.to, s.totalHours, s.daysWorked, s.logCount, s.avgHoursPerDay, s.productivityPercent));
            out.print("\"hoursByDate\":" + object(rs.hoursByDate(logs, null, null), true) + ",");
            out.print("\"hoursByTask\":" + object(rs.hoursByTask(logs), false) + "}");
        } catch (DatabaseException e) {
            LOG.log(Level.SEVERE, "API failed", e);
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().write("{\"error\":\"Database problem\"}");
        }
    }

    private static String object(Map<?, Double> map, boolean dates) {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<?, Double> e : map.entrySet()) {
            if (!first) sb.append(',');
            first = false;
            String key = dates ? DateTimeFormatter.ISO_LOCAL_DATE.format((java.time.LocalDate) e.getKey()) : String.valueOf(e.getKey());
            sb.append('"').append(Html.json(key)).append("\":").append(String.format(Locale.ROOT, "%.2f", e.getValue()));
        }
        return sb.append('}').toString();
    }
}
