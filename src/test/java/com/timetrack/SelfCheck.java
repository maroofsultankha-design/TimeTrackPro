package com.timetrack;

import com.timetrack.dao.TimeLogDAO;
import com.timetrack.exception.DatabaseException;
import com.timetrack.exception.ValidationException;
import com.timetrack.model.TimeLog;
import com.timetrack.service.ReportService;
import com.timetrack.service.TimeLogService;
import com.timetrack.util.PasswordUtil;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** Plain-Java checks (no database needed). Run: java -cp out:out-test com.timetrack.SelfCheck */
public class SelfCheck {

    /** In-memory stand-in for the MySQL DAO. */
    static class FakeLogDAO extends TimeLogDAO {
        final List<TimeLog> rows = new ArrayList<>();
        int next = 1;

        @Override public int add(TimeLog l) { l.setId(next++); rows.add(l); return l.getId(); }

        @Override public List<TimeLog> search(Integer u, LocalDate f, LocalDate t, String q) {
            List<TimeLog> out = new ArrayList<>();
            for (TimeLog l : rows) {
                if (u != null && l.getUserId() != u) continue;
                if (f != null && l.getLogDate().isBefore(f)) continue;
                if (t != null && l.getLogDate().isAfter(t)) continue;
                if (q != null && !q.isBlank() && !l.getTask().contains(q)) continue;
                out.add(l);
            }
            return out;
        }
    }

    static void check(boolean ok, String what) {
        System.out.println((ok ? "PASS  " : "FAIL  ") + what);
        if (!ok) System.exit(1);
    }

    static boolean rejects(TimeLogService s, int user, LocalDate d, String a, String b, String task)
            throws DatabaseException {
        try {
            s.addLog(user, d, LocalTime.parse(a), LocalTime.parse(b), task);
            return false;
        } catch (ValidationException e) {
            return true;
        }
    }

    public static void main(String[] args) throws Exception {
        check(TimeLog.calculateHours(LocalTime.of(9, 0), LocalTime.of(10, 30)) == 1.5, "hours 09:00-10:30 = 1.5");
        String hash = PasswordUtil.hash("secret1");
        check(PasswordUtil.verify("secret1", hash) && !PasswordUtil.verify("wrong", hash), "password hash and verify");

        FakeLogDAO dao = new FakeLogDAO();
        TimeLogService svc = new TimeLogService(dao);
        LocalDate day = LocalDate.now().minusDays(1);
        svc.addLog(1, day, LocalTime.of(9, 0), LocalTime.of(12, 0), "Design");
        check(dao.rows.size() == 1, "valid log is saved");
        check(rejects(svc, 1, day, "11:00", "13:00", "Overlap"), "overlapping log is rejected");
        check(rejects(svc, 1, day, "15:00", "14:00", "Backwards"), "end before start is rejected");
        check(rejects(svc, 1, day, "15:00", "16:00", "  "), "empty task is rejected");
        check(rejects(svc, 1, LocalDate.now().plusDays(1), "09:00", "10:00", "Future"), "future date is rejected");
        svc.addLog(2, day, LocalTime.of(11, 0), LocalTime.of(13, 0), "Other user, same time");
        check(dao.rows.size() == 2, "overlap check is per user");

        ReportService rs = new ReportService();
        List<TimeLog> logs = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            TimeLog l = new TimeLog(i, 1, day.minusDays(i), LocalTime.of(9, 0), LocalTime.of(17, 0),
                    i == 2 ? "Review" : "Coding");
            l.setUserName("Asha");
            logs.add(l);
        }
        ReportService.Summary s = rs.summarize(logs, 8);
        check(s.totalHours == 24 && s.daysWorked == 3 && s.productivityPercent == 100, "summary: 24 h, 3 days, 100 %");
        check(rs.hoursByTask(logs).keySet().iterator().next().equals("Coding"), "tasks are sorted by hours");
        check(rs.hoursByDate(logs, day.minusDays(4), day).size() == 5, "days without logs are filled with zero");
        check(rs.summarize(new ArrayList<>(), 8).productivityPercent == 0, "empty report gives 0 %");
        System.out.println("All checks passed.");
    }
}
