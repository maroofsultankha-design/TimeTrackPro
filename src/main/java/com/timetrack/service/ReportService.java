package com.timetrack.service;

import com.timetrack.model.TimeLog;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Turns a list of time logs into totals, productivity metrics, chart data and
 * text/CSV reports. Pure logic (no database, no Swing) so it is easy to test.
 */
public class ReportService {

    /** Headline numbers of a report. */
    public static class Summary {
        public final double totalHours;
        public final int daysWorked;
        public final int logCount;
        /** Average hours per person per working day. */
        public final double avgHoursPerDay;
        /** Average daily hours as a percentage of the configured daily target. */
        public final double productivityPercent;
        public final LocalDate busiestDay;

        Summary(double total, int days, int count, double avg, double productivity, LocalDate busiest) {
            this.totalHours = total; this.daysWorked = days; this.logCount = count;
            this.avgHoursPerDay = avg; this.productivityPercent = productivity; this.busiestDay = busiest;
        }
    }

    public Summary summarize(List<TimeLog> logs, double dailyTarget) {
        Map<LocalDate, Double> perDay = hoursByDate(logs, null, null);
        double total = logs.stream().mapToDouble(TimeLog::getHours).sum();
        int days = perDay.size();
        // "person-days": one per user per working day, so a team report is not inflated by headcount
        long personDays = logs.stream().map(l -> l.getUserId() + "|" + l.getLogDate()).distinct().count();
        double avg = personDays == 0 ? 0 : total / personDays;
        double productivity = (personDays == 0 || dailyTarget <= 0) ? 0 : avg / dailyTarget * 100;
        LocalDate busiest = perDay.entrySet().stream()
                .max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
        return new Summary(round(total), days, logs.size(), round(avg), round(productivity), busiest);
    }

    /**
     * Hours per calendar day, oldest first. When from/to are given and span at most 31 days,
     * days without any log are included as 0 so the chart shows the gaps.
     */
    public Map<LocalDate, Double> hoursByDate(List<TimeLog> logs, LocalDate from, LocalDate to) {
        Map<LocalDate, Double> map = new TreeMap<>();
        if (from != null && to != null && ChronoUnit.DAYS.between(from, to) <= 31) {
            for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) map.put(d, 0.0);
        }
        for (TimeLog log : logs) map.merge(log.getLogDate(), log.getHours(), Double::sum);
        map.replaceAll((d, h) -> round(h));
        return map;
    }

    public Map<String, Double> hoursByTask(List<TimeLog> logs) {
        return sortedTotals(logs, l -> l.getTask().toLowerCase().trim(), TimeLog::getTask);
    }

    public Map<String, Double> hoursByUser(List<TimeLog> logs) {
        return sortedTotals(logs, l -> String.valueOf(l.getUserName()), l -> String.valueOf(l.getUserName()));
    }

    /** Groups by a key, sums the hours and orders the result from the largest total to the smallest. */
    private Map<String, Double> sortedTotals(List<TimeLog> logs, Function<TimeLog, String> keyOf,
                                             Function<TimeLog, String> labelOf) {
        Map<String, String> labels = new HashMap<>();
        Map<String, Double> sums = logs.stream().collect(Collectors.groupingBy(l -> {
            String k = keyOf.apply(l);
            labels.putIfAbsent(k, labelOf.apply(l));
            return k;
        }, Collectors.summingDouble(TimeLog::getHours)));
        Map<String, Double> sorted = new LinkedHashMap<>();
        sums.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .forEach(e -> sorted.put(labels.get(e.getKey()), round(e.getValue())));
        return sorted;
    }

    /** Multi-line plain-text report shown in the "Detailed report" tab. */
    public String buildTextReport(String title, LocalDate from, LocalDate to, List<TimeLog> logs, double dailyTarget) {
        Summary s = summarize(logs, dailyTarget);
        StringBuilder sb = new StringBuilder();
        sb.append(title).append('\n').append("=".repeat(title.length())).append('\n');
        sb.append("Period            : ").append(from == null ? "start" : from)
          .append("  to  ").append(to == null ? "today" : to).append('\n');
        sb.append(String.format("Total hours       : %.2f%n", s.totalHours));
        sb.append(String.format("Days worked       : %d%n", s.daysWorked));
        sb.append(String.format("Log entries       : %d%n", s.logCount));
        sb.append(String.format("Average per day   : %.2f h (target %.1f h)%n", s.avgHoursPerDay, dailyTarget));
        sb.append(String.format("Productivity      : %.0f %%%n", s.productivityPercent));
        if (s.busiestDay != null) sb.append("Busiest day       : ").append(s.busiestDay).append('\n');

        Map<String, Double> users = hoursByUser(logs);
        if (users.size() > 1) {
            sb.append("\nHours by user\n-------------\n");
            users.forEach((name, h) -> sb.append(String.format("  %-24s %7.2f h%n", name, h)));
        }
        sb.append("\nHours by task\n-------------\n");
        hoursByTask(logs).forEach((task, h) -> sb.append(String.format("  %-34s %7.2f h%n", cut(task, 34), h)));

        sb.append("\nDaily totals\n------------\n");
        hoursByDate(logs, null, null).forEach((d, h) -> sb.append(String.format("  %s  %7.2f h%n", d, h)));
        return sb.toString();
    }

    /** Writes the logs as a CSV file that opens in Excel. */
    public void exportCsv(List<TimeLog> logs, Path file) throws IOException {
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(file, StandardCharsets.UTF_8))) {
            out.println("Date,User,Task,Start,End,Hours");
            for (TimeLog l : logs) {
                out.printf(java.util.Locale.ROOT, "%s,%s,%s,%s,%s,%.2f%n", l.getLogDate(), csv(l.getUserName()), csv(l.getTask()),
                        l.getStartTime(), l.getEndTime(), l.getHours());
            }
        }
    }

    /** Writes the logs as CSV to any writer (used by the web download servlet). */
    public void exportCsv(List<TimeLog> logs, java.io.Writer writer) {
        PrintWriter out = new PrintWriter(writer);
        out.print("Date,User,Task,Start,End,Hours\r\n");
        for (TimeLog l : logs) {
            out.printf(java.util.Locale.ROOT, "%s,%s,%s,%s,%s,%.2f\r\n", l.getLogDate(), csv(l.getUserName()), csv(l.getTask()),
                    l.getStartTime(), l.getEndTime(), l.getHours());
        }
        out.flush();
    }

    /** Quotes a CSV cell and neutralises spreadsheet formulas ("=", "+", "-", "@" at the start). */
    private String csv(String value) {
        String v = value == null ? "" : value;
        if (!v.isEmpty() && "=+-@".indexOf(v.charAt(0)) >= 0) v = "'" + v;
        return "\"" + v.replace("\"", "\"\"") + "\"";
    }

    private String cut(String text, int max) { return text.length() <= max ? text : text.substring(0, max - 1) + "…"; }

    private double round(double v) { return Math.round(v * 100) / 100.0; }
}
