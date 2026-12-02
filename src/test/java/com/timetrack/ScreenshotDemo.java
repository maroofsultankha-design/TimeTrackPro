package com.timetrack;

import com.timetrack.dao.SettingsDAO;
import com.timetrack.dao.TimeLogDAO;
import com.timetrack.dao.UserDAO;
import com.timetrack.model.*;
import com.timetrack.ui.*;
import com.timetrack.util.PasswordUtil;
import java.awt.image.BufferedImage;
import java.io.File;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;
import javax.imageio.ImageIO;
import javax.swing.*;

/**
 * Runs the real screens on in-memory sample data (no MySQL needed) and saves PNG screenshots.
 * Usage: java -cp out:out-test com.timetrack.ScreenshotDemo docs/screenshots
 */
public class ScreenshotDemo {
    static final List<User> USERS = new ArrayList<>();
    static final List<TimeLog> LOGS = new ArrayList<>();
    static SystemSettings settings = new SystemSettings();

    static class FakeUserDAO extends UserDAO {
        @Override public List<User> findAll() { return new ArrayList<>(USERS); }
        @Override public Optional<User> findByEmail(String e) {
            return USERS.stream().filter(u -> u.getEmail().equals(e)).findFirst();
        }
        @Override public int add(User u) { u.setId(USERS.size() + 1); USERS.add(u); return u.getId(); }
    }

    static class FakeLogDAO extends TimeLogDAO {
        @Override public List<TimeLog> search(Integer uid, LocalDate f, LocalDate t, String q) {
            List<TimeLog> out = new ArrayList<>();
            for (TimeLog l : LOGS) {
                if (uid != null && l.getUserId() != uid) continue;
                if (f != null && l.getLogDate().isBefore(f)) continue;
                if (t != null && l.getLogDate().isAfter(t)) continue;
                if (q != null && !q.isBlank() && !l.getTask().toLowerCase().contains(q.toLowerCase())) continue;
                out.add(l);
            }
            out.sort(Comparator.comparing(TimeLog::getLogDate).reversed().thenComparing(TimeLog::getStartTime));
            return out;
        }
        @Override public int add(TimeLog l) { l.setId(LOGS.size() + 1); LOGS.add(l); return l.getId(); }
    }

    static class FakeSettingsDAO extends SettingsDAO {
        @Override public SystemSettings load() { return settings; }
        @Override public void save(SystemSettings s) { settings = s; }
    }

    static void seed() {
        String hash = PasswordUtil.hash("demo123");
        USERS.add(new User(1, "Admin", "admin@timetrack.com", hash, Role.ADMIN));
        USERS.add(new User(2, "Asha Verma", "asha@timetrack.com", hash, Role.USER));
        USERS.add(new User(3, "Rohan Mehta", "rohan@timetrack.com", hash, Role.USER));
        USERS.add(new User(4, "Meera Iyer", "meera@timetrack.com", hash, Role.USER));
        for (User u : USERS) u.setCreatedAt(java.time.LocalDateTime.now().minusDays(20));
        String[] tasks = {"Database design", "UI development", "Code review", "Client meeting", "Documentation", "Testing"};
        Random rnd = new Random(7);
        int id = 1;
        for (int uid = 2; uid <= 4; uid++) {
            for (int d = 0; d < 28; d++) {
                LocalDate day = LocalDate.now().minusDays(d);
                if (day.getDayOfWeek().getValue() > 5 || rnd.nextInt(10) == 0) continue;     // weekends / odd day off
                int morning = 2 + rnd.nextInt(2), afternoon = 2 + rnd.nextInt(3);
                TimeLog a = new TimeLog(id++, uid, day, LocalTime.of(9, 0), LocalTime.of(9 + morning, rnd.nextBoolean() ? 30 : 0), tasks[rnd.nextInt(tasks.length)]);
                TimeLog b = new TimeLog(id++, uid, day, LocalTime.of(14, 0), LocalTime.of(14 + afternoon, 0), tasks[rnd.nextInt(tasks.length)]);
                for (TimeLog l : new TimeLog[]{a, b}) { l.setUserName(USERS.get(uid - 1).getName()); LOGS.add(l); }
            }
        }
    }

    static void snap(JFrame f, String file) throws Exception {
        Thread.sleep(500);
        BufferedImage img = new BufferedImage(f.getContentPane().getWidth(), f.getContentPane().getHeight(), BufferedImage.TYPE_INT_RGB);
        f.getContentPane().printAll(img.getGraphics());
        ImageIO.write(img, "png", new File(file));
        System.out.println("saved " + file);
    }

    public static void main(String[] args) throws Exception {
        String dir = args.length > 0 ? args[0] : "docs/screenshots";
        new File(dir).mkdirs();
        Theme.install();
        seed();
        AppContext ctx = new AppContext(new FakeUserDAO(), new FakeLogDAO(), new FakeSettingsDAO());

        LoginFrame login = new LoginFrame(ctx);
        SwingUtilities.invokeAndWait(() -> login.setVisible(true));
        snap(login, dir + "/login.png");
        login.dispose();

        AdminDashboard admin = new AdminDashboard(ctx, USERS.get(0));
        SwingUtilities.invokeAndWait(() -> admin.setVisible(true));
        String[] adminShots = {"admin-users", "admin-logs", "admin-reports", "admin-settings"};
        for (int i = 0; i < adminShots.length; i++) {
            final int tab = i;
            SwingUtilities.invokeAndWait(() -> admin.selectTab(tab));
            snap(admin, dir + "/" + adminShots[i] + ".png");
        }
        admin.dispose();

        UserDashboard user = new UserDashboard(ctx, USERS.get(1));
        SwingUtilities.invokeAndWait(() -> user.setVisible(true));
        String[] userShots = {"user-log-time", "user-my-logs", "user-productivity", "user-report"};
        for (int i = 0; i < userShots.length; i++) {
            final int tab = i;
            SwingUtilities.invokeAndWait(() -> user.selectTab(tab));
            snap(user, dir + "/" + userShots[i] + ".png");
        }
        // minimum window size, to prove the layout still fits
        SwingUtilities.invokeAndWait(() -> { user.setSize(980, 640); user.selectTab(2); });
        snap(user, dir + "/user-productivity-small.png");
        user.dispose();
        System.exit(0);
    }
}
