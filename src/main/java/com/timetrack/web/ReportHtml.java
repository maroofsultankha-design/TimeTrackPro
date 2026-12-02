package com.timetrack.web;

import com.timetrack.model.TimeLog;
import com.timetrack.service.ReportService;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Turns a list of logs into the same report the desktop app shows: four numbers, two charts, optional text. */
public final class ReportHtml {
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH);

    private ReportHtml() { }

    public static String render(ReportService reports, String title, List<TimeLog> logs,
                                LocalDate from, LocalDate to, double target, boolean detail) {
        ReportService.Summary s = reports.summarize(logs, target);
        boolean team = logs.stream().map(TimeLog::getUserId).distinct().count() > 1;
        Map<String, Double> daily = new LinkedHashMap<>();
        reports.hoursByDate(logs, from, to).forEach((d, h) -> daily.put(d.format(DAY), h));

        String level = s.productivityPercent >= 90 ? "good" : s.productivityPercent >= 60 ? "mid" : "low";
        StringBuilder sb = new StringBuilder();
        sb.append("<div class=\"stats\">")
          .append(stat("Total hours", String.format(Locale.ROOT, "%.1f h", s.totalHours), ""))
          .append(stat("Days worked", String.valueOf(s.daysWorked), ""))
          .append(stat("Average per day", String.format(Locale.ROOT, "%.1f h", s.avgHoursPerDay), ""))
          .append(stat("Productivity", String.format(Locale.ROOT, "%.0f%%", s.productivityPercent), level))
          .append("</div><div class=\"charts\"><div class=\"card\">")
          .append(Charts.bar(team ? "Team hours per day" : "Hours per day", daily, team ? -1 : target))
          .append("</div><div class=\"card\">")
          .append(Charts.donut("Hours by task", reports.hoursByTask(logs)))
          .append("</div></div>");
        if (detail) {
            sb.append("<div class=\"card\"><h2>Detailed report</h2><pre class=\"report\">")
              .append(Html.esc(reports.buildTextReport(title, from, to, logs, target))).append("</pre></div>");
        }
        return sb.toString();
    }

    private static String stat(String caption, String value, String level) {
        return "<div class=\"stat " + level + "\"><span>" + Html.esc(caption) + "</span><b>" + Html.esc(value) + "</b></div>";
    }
}
