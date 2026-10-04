package com.timetrack.service;

import com.timetrack.model.TimeEntry;
import java.time.LocalDate;
import java.time.temporal.IsoFields;
import java.util.*;

/** Turns a list of sessions into totals (collections + generics). Pure functions, easy to test. */
public class ReportService {

    /** Total seconds per calendar day, newest day first. */
    public Map<LocalDate, Long> dailyTotals(List<TimeEntry> entries) {
        Map<LocalDate, Long> totals = new TreeMap<>(Comparator.reverseOrder());
        for (TimeEntry e : entries)
            totals.merge(e.getStartTime().toLocalDate(), e.getDurationSeconds(), Long::sum);
        return totals;
    }

    /** Total seconds per ISO week (label like "2026-W40"), newest week first. */
    public Map<String, Long> weeklyTotals(List<TimeEntry> entries) {
        Map<String, Long> totals = new TreeMap<>(Comparator.reverseOrder());
        for (TimeEntry e : entries) {
            LocalDate d = e.getStartTime().toLocalDate();
            String week = String.format("%d-W%02d", d.get(IsoFields.WEEK_BASED_YEAR),
                    d.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR));
            totals.merge(week, e.getDurationSeconds(), Long::sum);
        }
        return totals;
    }

    /** Total seconds per project, biggest first. */
    public Map<String, Long> totalsByProject(List<TimeEntry> entries) {
        Map<String, Long> raw = new HashMap<>();
        for (TimeEntry e : entries) {
            String project = e.getProjectName() == null ? "(unknown)" : e.getProjectName();
            raw.merge(project, e.getDurationSeconds(), Long::sum);
        }
        List<Map.Entry<String, Long>> sorted = new ArrayList<>(raw.entrySet());
        sorted.sort(Map.Entry.<String, Long>comparingByValue().reversed());
        Map<String, Long> result = new LinkedHashMap<>();
        for (Map.Entry<String, Long> en : sorted) result.put(en.getKey(), en.getValue());
        return result;
    }

    /** Sum of all session durations. */
    public long grandTotal(List<TimeEntry> entries) {
        return entries.stream().mapToLong(TimeEntry::getDurationSeconds).sum();
    }
}
