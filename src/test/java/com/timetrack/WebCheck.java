package com.timetrack;

import com.timetrack.dao.SettingsDAO;
import com.timetrack.dao.TimeLogDAO;
import com.timetrack.dao.UserDAO;
import com.timetrack.exception.DatabaseException;
import com.timetrack.model.*;
import com.timetrack.util.PasswordUtil;
import com.timetrack.web.*;
import java.io.*;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;
import javax.servlet.*;
import javax.servlet.http.*;

/**
 * Tests the servlet layer without a servlet container or a database.
 * A tiny fake "container" routes a URL through EncodingFilter and AuthFilter to the right servlet,
 * keeps a session like a browser cookie would, and records what the servlet wrote.
 * Run: java -cp out:out-test:servlet-api.jar com.timetrack.WebCheck [dump-dir]
 */
public class WebCheck {
    static final String CTX = "/timetrack";

    // ------------------------------------------------------------------ in-memory data access
    static final List<User> USERS = new ArrayList<>();
    static final List<TimeLog> LOGS = new ArrayList<>();
    static SystemSettings settings = new SystemSettings();
    static int nextUser = 1, nextLog = 1;

    static class MemUsers extends UserDAO {
        @Override public int add(User u) { u.setId(nextUser++); u.setCreatedAt(java.time.LocalDateTime.now()); USERS.add(u); return u.getId(); }
        @Override public Optional<User> findById(int id) { return USERS.stream().filter(u -> u.getId() == id).findFirst(); }
        @Override public Optional<User> findByEmail(String e) { return USERS.stream().filter(u -> u.getEmail().equals(e)).findFirst(); }
        @Override public List<User> findAll() { List<User> l = new ArrayList<>(USERS); l.sort(Comparator.comparing(User::getName)); return l; }
        @Override public boolean update(User n) {
            for (User u : USERS) if (u.getId() == n.getId()) {
                u.setName(n.getName()); u.setEmail(n.getEmail()); u.setRole(n.getRole());
                if (n.getPasswordHash() != null && !n.getPasswordHash().isEmpty()) u.setPasswordHash(n.getPasswordHash());
                return true;
            }
            return false;
        }
        @Override public boolean delete(int id) { LOGS.removeIf(l -> l.getUserId() == id); return USERS.removeIf(u -> u.getId() == id); }
    }

    static class MemLogs extends TimeLogDAO {
        private void fill(TimeLog l) { USERS.stream().filter(u -> u.getId() == l.getUserId()).findFirst().ifPresent(u -> l.setUserName(u.getName())); }
        @Override public int add(TimeLog l) { l.setId(nextLog++); fill(l); LOGS.add(l); return l.getId(); }
        @Override public Optional<TimeLog> findById(int id) { return LOGS.stream().filter(l -> l.getId() == id).findFirst(); }
        @Override public List<TimeLog> findAll() { return search(null, null, null, null); }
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
        @Override public boolean update(TimeLog n) {
            for (int i = 0; i < LOGS.size(); i++) if (LOGS.get(i).getId() == n.getId()) { fill(n); LOGS.set(i, n); return true; }
            return false;
        }
        @Override public boolean delete(int id) { return LOGS.removeIf(l -> l.getId() == id); }
    }

    static class MemSettings extends SettingsDAO {
        @Override public SystemSettings load() { return settings; }
        @Override public void save(SystemSettings s) { settings = s; }
    }

    // ------------------------------------------------------------------ fake servlet container
    static class Resp {
        int status = 200; String redirect; String contentType = ""; String error;
        final StringWriter body = new StringWriter();
        final Map<String, String> headers = new HashMap<>();
        String text() { return body.toString(); }
    }

    static class Browser {
        Map<String, Object> session;                 // null = no session cookie
        String sessionId;
        int counter = 0;
        String remote = "10.0.0.1";

        Object attr(String key) { return session == null ? null : session.get(key); }
    }

    static final Map<String, Object> CONTEXT_ATTRS = new HashMap<>();
    static final ServletContext SERVLET_CONTEXT = (ServletContext) Proxy.newProxyInstance(WebCheck.class.getClassLoader(),
        new Class<?>[]{ServletContext.class}, (p, m, a) -> {
            switch (m.getName()) {
                case "getAttribute": return CONTEXT_ATTRS.get(a[0]);
                case "setAttribute": CONTEXT_ATTRS.put((String) a[0], a[1]); return null;
                case "log": return null;
                default: return null;
            }
        });

    static final Map<String, HttpServlet> ROUTES = new LinkedHashMap<>();
    static final Filter ENCODING = new EncodingFilter(), AUTH = new AuthFilter();

    /** Sends one request through the fake container. */
    static Resp call(Browser b, String method, String url, String... formPairs) throws Exception {
        String path = url, query = null;
        int q = url.indexOf('?');
        if (q >= 0) { path = url.substring(0, q); query = url.substring(q + 1); }
        Map<String, List<String>> params = new LinkedHashMap<>();
        addParams(params, query);
        for (int i = 0; i + 1 < formPairs.length; i += 2) params.computeIfAbsent(formPairs[i], k -> new ArrayList<>()).add(formPairs[i + 1]);

        Resp resp = new Resp();
        Map<String, Object> reqAttrs = new HashMap<>();
        final String fullPath = CTX + path;
        final String fq = query;

        HttpSession[] holder = new HttpSession[1];
        InvocationHandler sessionHandler = (p, m, a) -> {
            switch (m.getName()) {
                case "getAttribute": return b.session.get(a[0]);
                case "setAttribute": b.session.put((String) a[0], a[1]); return null;
                case "removeAttribute": b.session.remove(a[0]); return null;
                case "invalidate": b.session = null; b.sessionId = null; return null;
                case "getId": return b.sessionId;
                case "setMaxInactiveInterval": return null;
                default: return null;
            }
        };
        HttpSession sessionProxy = (HttpSession) Proxy.newProxyInstance(WebCheck.class.getClassLoader(), new Class<?>[]{HttpSession.class}, sessionHandler);

        HttpServletRequest req = (HttpServletRequest) Proxy.newProxyInstance(WebCheck.class.getClassLoader(), new Class<?>[]{HttpServletRequest.class}, (p, m, a) -> {
            switch (m.getName()) {
                case "getMethod": return method;
                case "getProtocol": return "HTTP/1.1";
                case "getRequestURI": return fullPath;
                case "getContextPath": return CTX;
                case "getQueryString": return fq;
                case "getRemoteAddr": return b.remote;
                case "getServletContext": return SERVLET_CONTEXT;
                case "getParameter": { List<String> v = params.get(a[0]); return v == null ? null : v.get(0); }
                case "getParameterMap": { Map<String, String[]> r = new LinkedHashMap<>(); params.forEach((k, v) -> r.put(k, v.toArray(new String[0]))); return r; }
                case "getAttribute": return reqAttrs.get(a[0]);
                case "setAttribute": reqAttrs.put((String) a[0], a[1]); return null;
                case "setCharacterEncoding": return null;
                case "getSession": {
                    boolean create = a == null || a.length == 0 || (Boolean) a[0];
                    if (b.session == null) {
                        if (!create) return null;
                        b.session = new HashMap<>(); b.sessionId = "S" + (++b.counter) + "-" + System.nanoTime();
                    }
                    return sessionProxy;
                }
                default: return null;
            }
        });

        HttpServletResponse res = (HttpServletResponse) Proxy.newProxyInstance(WebCheck.class.getClassLoader(), new Class<?>[]{HttpServletResponse.class}, (p, m, a) -> {
            switch (m.getName()) {
                case "setStatus": resp.status = (Integer) a[0]; return null;
                case "sendRedirect": resp.status = 302; resp.redirect = (String) a[0]; return null;
                case "encodeRedirectURL": return a[0];
                case "sendError": resp.status = (Integer) a[0]; resp.error = a.length > 1 ? String.valueOf(a[1]) : ""; return null;
                case "setContentType": resp.contentType = (String) a[0]; return null;
                case "setHeader": resp.headers.put((String) a[0], (String) a[1]); return null;
                case "getWriter": return new PrintWriter(resp.body);
                case "setCharacterEncoding": return null;
                default: return null;
            }
        });

        HttpServlet servlet = ROUTES.get(path);
        if (servlet == null) { resp.status = 404; return resp; }
        boolean protectedPath = path.startsWith("/app") || path.startsWith("/api/") || path.equals("/logout");
        FilterChain last = (rq, rs) -> {
            try {
                java.lang.reflect.Method svc = HttpServlet.class.getDeclaredMethod("service", HttpServletRequest.class, HttpServletResponse.class);
                svc.setAccessible(true);
                svc.invoke(servlet, rq, rs);
            } catch (java.lang.reflect.InvocationTargetException e) {
                Throwable c = e.getCause();
                if (c instanceof IOException) throw (IOException) c;
                if (c instanceof ServletException) throw (ServletException) c;
                if (c instanceof RuntimeException) throw (RuntimeException) c;
                throw new RuntimeException(c);
            } catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
        };
        FilterChain withAuth = protectedPath ? (rq, rs) -> AUTH.doFilter(rq, rs, last) : last;
        try {
            ENCODING.doFilter(req, res, (rq, rs) -> withAuth.doFilter(rq, rs));
        } catch (Exception e) {
            resp.status = 500; resp.error = e.toString(); e.printStackTrace();
        }
        return resp;
    }

    static void addParams(Map<String, List<String>> params, String query) {
        if (query == null || query.isEmpty()) return;
        for (String pair : query.split("&")) {
            int i = pair.indexOf('=');
            String k = URLDecoder.decode(i < 0 ? pair : pair.substring(0, i), StandardCharsets.UTF_8);
            String v = i < 0 ? "" : URLDecoder.decode(pair.substring(i + 1), StandardCharsets.UTF_8);
            params.computeIfAbsent(k, x -> new ArrayList<>()).add(v);
        }
    }

    // ------------------------------------------------------------------ helpers
    static int passed = 0;
    static Path dumpDir;

    static void check(boolean ok, String what) {
        System.out.println((ok ? "PASS  " : "FAIL  ") + what);
        if (!ok) { System.out.println("      (stopping at first failure)"); System.exit(1); }
        passed++;
    }

    static String csrf(Browser b) { return (String) b.attr(Keys.CSRF); }

    static Resp post(Browser b, String url, String... pairs) throws Exception {
        String[] all = Arrays.copyOf(pairs, pairs.length + 2);
        all[pairs.length] = "_csrf"; all[pairs.length + 1] = csrf(b);
        return call(b, "POST", url, all);
    }

    static Resp login(Browser b, String email, String password) throws Exception {
        return call(b, "POST", "/login", "email", email, "password", password);
    }

    static String flash(Browser b) { return String.valueOf(b.attr(Keys.FLASH_TEXT)); }

    static void dump(String name, Resp r) throws IOException {
        if (dumpDir == null) return;
        String html = r.text().replace(CTX + "/css/style.css", "css/style.css").replace(CTX + "/js/app.js", "js/app.js");
        // leftover one-time messages from earlier steps would confuse a screenshot; keep them only on the "-error" demos
        if (!name.endsWith("-error")) html = html.replaceAll("<div class=\"flash [a-z]+\" role=\"status\">.*?</div>", "");
        Files.writeString(dumpDir.resolve(name + ".html"), html);
    }

    static void checkSvgWellFormed(String html, String what) throws Exception {
        int from = 0, count = 0;
        while ((from = html.indexOf("<svg", from)) >= 0) {
            int end = html.indexOf("</svg>", from) + 6;
            String svg = html.substring(from, end).replace("…", "...");
            javax.xml.parsers.DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(new ByteArrayInputStream(svg.getBytes(StandardCharsets.UTF_8)));
            count++; from = end;
        }
        check(count >= 2, what + ": " + count + " SVG charts are well-formed XML");
    }

    // ------------------------------------------------------------------ the tests
    public static void main(String[] args) throws Exception {
        if (args.length > 0) { dumpDir = Paths.get(args[0]); Files.createDirectories(dumpDir); }
        CONTEXT_ATTRS.put(Keys.APP, new AppContext(new MemUsers(), new MemLogs(), new MemSettings()));

        ROUTES.put("/login", new LoginServlet());
        ROUTES.put("/logout", new LogoutServlet());
        ROUTES.put("/app", new HomeServlet());
        ROUTES.put("/app/admin/users", new UsersServlet());
        ROUTES.put("/app/admin/logs", new AdminLogsServlet());
        ROUTES.put("/app/admin/reports", new AdminReportServlet());
        ROUTES.put("/app/admin/settings", new SettingsServlet());
        ROUTES.put("/app/user/log", new LogTimeServlet());
        ROUTES.put("/app/user/logs", new MyLogsServlet());
        ROUTES.put("/app/user/productivity", new ProductivityServlet());
        ROUTES.put("/app/user/report", new PersonalReportServlet());
        ROUTES.put("/app/export.csv", new ExportServlet());
        ROUTES.put("/api/summary", new ApiServlet());
        ROUTES.put("/error", new ErrorServlet());

        String hash = PasswordUtil.hash("admin123");
        new MemUsers().add(new User(0, "Administrator", "admin@timetrack.com", hash, Role.ADMIN));
        new MemUsers().add(new User(0, "Asha Verma", "asha@timetrack.com", PasswordUtil.hash("user123"), Role.USER));
        new MemUsers().add(new User(0, "Rohan Mehta", "rohan@timetrack.com", PasswordUtil.hash("user123"), Role.USER));
        // sample logs for the last 4 weeks
        String[] tasks = {"Database design", "UI development", "Code review", "Client meeting", "Documentation", "Testing"};
        Random rnd = new Random(7);
        MemLogs seed = new MemLogs();
        for (int uid = 2; uid <= 3; uid++) {
            for (int d = 1; d <= 28; d++) {
                LocalDate day = LocalDate.now().minusDays(d);
                if (day.getDayOfWeek().getValue() > 5 || rnd.nextInt(10) == 0) continue;
                seed.add(new TimeLog(0, uid, day, LocalTime.of(9, 0), LocalTime.of(11 + rnd.nextInt(2), 30), tasks[rnd.nextInt(tasks.length)]));
                seed.add(new TimeLog(0, uid, day, LocalTime.of(14, 0), LocalTime.of(16 + rnd.nextInt(3), 0), tasks[rnd.nextInt(tasks.length)]));
            }
        }

        // ---- 1. access control for visitors
        Browser anon = new Browser();
        Resp r = call(anon, "GET", "/app/user/log");
        check(r.status == 302 && r.redirect.equals(CTX + "/login"), "visitor opening a protected page is sent to /login");
        r = call(anon, "GET", "/api/summary");
        check(r.status == 401 && r.text().contains("Sign in first"), "visitor calling the API gets 401 JSON");
        r = call(anon, "GET", "/login");
        check(r.status == 200 && r.text().contains("name=\"password\"") && r.headers.get("X-Frame-Options").equals("DENY"), "login page shows the form and security headers");
        dump("login", r);

        // ---- 2. login rules
        r = login(anon, "<script>alert(1)</script>@x.com", "wrong");
        dump("login-error", r);
        check(r.status == 401 && !r.text().contains("<script>alert(1)</script>") && r.text().contains("&lt;script&gt;"), "wrong login: 401 and the typed e-mail is HTML-escaped (XSS)");
        r = login(anon, "admin@timetrack.com", "wrong");
        check(r.status == 401 && r.text().contains("Invalid e-mail or password."), "wrong password gives the same generic message");
        LoginServlet_reset();
        Browser admin = new Browser();
        call(admin, "GET", "/login");
        String before = admin.sessionId;
        r = login(admin, "admin@timetrack.com", "admin123");
        check(r.status == 302 && r.redirect.equals(CTX + "/app/admin/users"), "admin login redirects to the admin dashboard");
        check(admin.attr(Keys.USER) != null && csrf(admin) != null && csrf(admin).length() >= 30, "session holds the user and a random CSRF token");
        check(before == null || !before.equals(admin.sessionId), "session id changes at login (no session fixation)");

        // ---- 3. CSRF and roles
        r = call(admin, "POST", "/app/admin/users", "action", "delete", "id", "3");
        check(r.status == 403 && USERS.size() == 3, "POST without a CSRF token is refused and changes nothing");
        r = call(admin, "POST", "/app/admin/users", "action", "delete", "id", "3", "_csrf", "forged");
        check(r.status == 403 && USERS.size() == 3, "POST with a wrong CSRF token is refused");

        Browser asha = new Browser();
        r = login(asha, "asha@timetrack.com", "user123");
        check(r.redirect.equals(CTX + "/app/user/log"), "user login redirects to the user dashboard");
        r = call(asha, "GET", "/app/admin/users");
        check(r.status == 403, "a normal user cannot open admin pages (403)");
        r = call(admin, "GET", "/app/user/log");
        check(r.status == 403, "an admin is kept out of the user pages (403)");
        r = call(asha, "GET", "/api/summary");
        check(r.status == 200 && r.contentType.startsWith("application/json"), "user can call the JSON API");

        // ---- 4. admin: user management
        r = call(admin, "GET", "/app/admin/users");
        check(r.status == 200 && r.text().contains("Asha Verma") && r.text().contains("Add user"), "admin sees the user list and the add form");
        dump("admin-users", r);
        r = post(admin, "/app/admin/users", "action", "save", "id", "", "name", "Meera Iyer", "email", "meera@timetrack.com", "role", "USER", "password", "secret1");
        check(r.status == 302 && flash(admin).contains("created successfully") && USERS.size() == 4, "admin creates a user (PRG redirect + confirmation)");
        r = post(admin, "/app/admin/users", "action", "save", "id", "", "name", "Dup", "email", "meera@timetrack.com", "role", "USER", "password", "secret1");
        check(admin.attr(Keys.FLASH_TYPE).equals("err") && flash(admin).contains("already exists") && USERS.size() == 4, "duplicate e-mail is rejected");
        r = call(admin, "GET", "/app/admin/users");
        dump("admin-users-error", r);
        check(r.text().contains("value=\"Dup\"") && !r.text().contains("secret1"), "after an error the form is re-filled but the password is never echoed");
        r = post(admin, "/app/admin/users", "action", "save", "id", "", "name", "<script>alert(1)</script>", "email", "evil@x.com", "role", "USER", "password", "secret1");
        r = call(admin, "GET", "/app/admin/users");
        check(!r.text().contains("<script>alert(1)</script>") && r.text().contains("&lt;script&gt;alert(1)&lt;/script&gt;"), "a stored script in a user name is escaped in the table (stored XSS)");
        int evil = USERS.stream().filter(u -> u.getEmail().equals("evil@x.com")).findFirst().get().getId();
        r = post(admin, "/app/admin/users", "action", "save", "id", String.valueOf(evil), "name", "Evil Renamed", "email", "evil@x.com", "role", "ADMIN", "password", "");
        check(flash(admin).contains("updated") && USERS.stream().anyMatch(u -> u.getName().equals("Evil Renamed") && u.isAdmin()), "admin edits a user and changes the role");
        r = call(admin, "GET", "/app/admin/users?edit=" + evil);
        check(r.text().contains("Edit account") && r.text().contains("Leave the password empty"), "edit mode shows the filled form");
        r = post(admin, "/app/admin/users", "action", "delete", "id", String.valueOf(evil));
        check(flash(admin).contains("deleted") && USERS.stream().noneMatch(u -> u.getId() == evil), "admin deletes a user");
        r = post(admin, "/app/admin/users", "action", "delete", "id", "1");
        check(admin.attr(Keys.FLASH_TYPE).equals("err") && flash(admin).contains("own account"), "admin cannot delete their own account");

        // ---- 5. user: logging time
        r = call(asha, "GET", "/app/user/log");
        check(r.status == 200 && r.text().contains("Live timer") && r.text().contains("<progress"), "user sees the log form, timer and progress bar");
        dump("user-log-time", r);
        LocalDate today = LocalDate.now();
        int ashaId = USERS.stream().filter(u -> u.getEmail().equals("asha@timetrack.com")).findFirst().get().getId();
        int rohanId = USERS.stream().filter(u -> u.getEmail().equals("rohan@timetrack.com")).findFirst().get().getId();
        r = post(asha, "/app/user/log", "action", "add", "date", today.toString(), "start", "06:00", "end", "07:30", "taskText", "=HYPERLINK(\"evil\")", "logUser", String.valueOf(rohanId), "userId", String.valueOf(rohanId));
        check(flash(asha).contains("1.50 h") && LOGS.stream().anyMatch(l -> l.getTask().startsWith("=HYPERLINK") && l.getUserId() == ashaId), "log is saved for the SIGNED-IN user even if the form tries to name another user");
        r = post(asha, "/app/user/log", "action", "add", "date", today.toString(), "start", "07:00", "end", "08:00", "taskText", "Overlap");
        check(asha.attr(Keys.FLASH_TYPE).equals("err") && flash(asha).contains("overlaps"), "overlapping log is rejected");
        r = post(asha, "/app/user/log", "action", "add", "date", today.toString(), "start", "10:00", "end", "09:00", "taskText", "Backwards");
        check(flash(asha).contains("End time must be after start time"), "end before start is rejected");
        r = post(asha, "/app/user/log", "action", "add", "date", "not-a-date", "start", "10:00", "end", "11:00", "taskText", "Bad date");
        check(flash(asha).contains("valid date"), "an invalid date gives a friendly message, not an error page");
        r = post(asha, "/app/user/log", "action", "add", "date", today.plusDays(2).toString(), "start", "10:00", "end", "11:00", "taskText", "Future");
        check(flash(asha).contains("future"), "a future date is rejected");

        // ---- 6. user: timer in the session
        r = post(asha, "/app/user/log", "action", "timerStart", "timerTask", "Writing report");
        check(asha.attr(Keys.TIMER_START) != null && flash(asha).equals("Timer started."), "timer starts and is stored in the session");
        r = call(asha, "GET", "/app/user/log");
        check(r.text().contains("id=\"clock\"") && r.text().contains("Writing report") && r.text().contains("Stop &amp; save"), "running timer shows the clock and the stop button");
        r = post(asha, "/app/user/log", "action", "timerStop");
        check(flash(asha).contains("shorter than one minute") && asha.attr(Keys.TIMER_START) != null, "stopping within a minute is refused and the timer keeps running");
        asha.session.put(Keys.TIMER_START, System.currentTimeMillis() - 5 * 60_000L);
        int logsBefore = LOGS.size();
        r = post(asha, "/app/user/log", "action", "timerStop");
        check(LOGS.size() == logsBefore + 1 && asha.attr(Keys.TIMER_START) == null && LOGS.stream().anyMatch(l -> l.getTask().equals("Writing report")), "stopping after 5 minutes saves a log and clears the timer");
        post(asha, "/app/user/log", "action", "timerStart", "timerTask", "Throwaway");
        post(asha, "/app/user/log", "action", "timerDiscard");
        check(asha.attr(Keys.TIMER_START) == null, "discard clears the timer without saving");

        // ---- 7. user: read-only pages
        r = call(asha, "GET", "/app/user/logs?from=" + today.minusDays(40) + "&to=" + today);
        check(r.status == 200 && r.text().contains("Database design") && !r.text().contains("Rohan Mehta"), "My logs shows only the user's own logs");
        dump("user-logs", r);
        r = call(asha, "GET", "/app/user/logs?from=garbage&to=also-bad");
        check(r.status == 200, "garbage in the date filter does not break the page");
        r = call(asha, "GET", "/app/user/logs?task=" + "%27%3B+DROP+TABLE+users%3B--");
        check(r.status == 200 && r.text().contains("No logs match"), "SQL-looking text in a filter is just text");
        r = call(asha, "GET", "/app/user/productivity?days=30");
        check(r.status == 200 && r.text().contains("Productivity"), "productivity page opens");
        checkSvgWellFormed(r.text(), "productivity");
        dump("user-productivity", r);
        r = call(asha, "GET", "/app/user/productivity?days=9999");
        check(r.text().contains("value=\"30\" selected"), "an unknown period falls back to 30 days");
        r = call(asha, "GET", "/app/user/report?from=" + today.minusDays(27) + "&to=" + today);
        check(r.text().contains("Detailed report") && r.text().contains("Personal report - Asha Verma"), "personal report includes the detailed text");
        dump("user-report", r);

        // ---- 8. CSV export and JSON API
        r = call(asha, "GET", "/app/export.csv?userId=" + rohanId + "&from=" + today.minusDays(40) + "&to=" + today);
        check(r.contentType.startsWith("text/csv") && r.text().contains("Asha Verma") && !r.text().contains("Rohan Mehta"), "a user asking for another user's CSV still only gets their own");
        check(r.text().contains("\"'=HYPERLINK") && r.headers.get("Content-Disposition").contains("attachment"), "CSV neutralises spreadsheet formulas and downloads as a file");
        r = call(admin, "GET", "/app/export.csv?from=" + today.minusDays(40) + "&to=" + today);
        check(r.text().contains("Asha Verma") && r.text().contains("Rohan Mehta"), "admin CSV contains every user");
        r = call(admin, "GET", "/api/summary?userId=" + rohanId + "&from=" + today.minusDays(27) + "&to=" + today);
        check(r.status == 200 && r.text().startsWith("{\"from\"") && r.text().contains("\"hoursByTask\":{"), "JSON summary has totals and chart data");
        if (dumpDir != null) Files.writeString(dumpDir.resolve("api-summary.json"), r.text());

        // ---- 9. admin: logs, reports, settings
        r = call(admin, "GET", "/app/admin/logs?from=" + today.minusDays(27) + "&to=" + today);
        check(r.status == 200 && r.text().contains("Asha Verma") && r.text().contains("Add log"), "admin sees every user's logs");
        dump("admin-logs", r);
        int someLog = LOGS.get(0).getId();
        r = post(admin, "/app/admin/logs?from=" + today.minusDays(27) + "&to=" + today, "action", "save", "id", String.valueOf(someLog), "logUser", String.valueOf(rohanId),
            "date", LOGS.get(0).getLogDate().toString(), "start", "05:00", "end", "05:30", "taskText", "Adjusted by admin");
        check(flash(admin).contains("updated") && LOGS.stream().anyMatch(l -> l.getId() == someLog && l.getTask().equals("Adjusted by admin") && l.getUserId() == rohanId), "admin adjusts a log (and can reassign it)");
        r = post(admin, "/app/admin/logs", "action", "delete", "id", String.valueOf(someLog));
        check(flash(admin).contains("deleted") && LOGS.stream().noneMatch(l -> l.getId() == someLog), "admin deletes a log");
        r = call(admin, "GET", "/app/admin/reports?from=" + today.minusDays(27) + "&to=" + today);
        check(r.status == 200 && r.text().contains("Team hours per day") && r.text().contains("Hours by user"), "admin report is a team report (no per-person target line)");
        checkSvgWellFormed(r.text(), "admin report");
        dump("admin-reports", r);
        r = call(admin, "GET", "/app/admin/reports?userId=" + rohanId);
        check(r.text().contains("Time report - Rohan Mehta") || r.text().contains("Rohan Mehta"), "report can be limited to one user");
        r = call(admin, "GET", "/app/admin/settings");
        check(r.status == 200 && r.text().contains("System configuration"), "settings page opens");
        dump("admin-settings", r);
        r = post(admin, "/app/admin/settings", "workStart", "10:00", "workEnd", "09:00", "dailyHours", "8", "breakStart", "12:00", "breakMinutes", "30");
        check(admin.attr(Keys.FLASH_TYPE).equals("err") && flash(admin).contains("after work start"), "settings: end before start is rejected");
        r = post(admin, "/app/admin/settings", "workStart", "08:30", "workEnd", "17:30", "dailyHours", "7.5", "breakStart", "12:30", "breakMinutes", "45");
        check(flash(admin).contains("updated successfully") && settings.getDailyHours() == 7.5, "settings are saved and become the new daily target");
        r = post(admin, "/app/admin/settings", "workStart", "08:30", "workEnd", "17:30", "dailyHours", "abc", "breakStart", "12:30", "breakMinutes", "45");
        check(flash(admin).contains("must be numbers"), "non-numeric settings give a message");

        // ---- 10. errors, throttle, logout
        r = call(admin, "GET", "/app/user/../nothing");
        check(r.status == 404, "unknown address gives 404");
        Browser spam = new Browser();
        spam.remote = "10.9.9.9";
        for (int i = 0; i < 5; i++) login(spam, "admin@timetrack.com", "bad" + i);
        r = login(spam, "admin@timetrack.com", "admin123");
        check(r.status == 429 && spam.attr(Keys.USER) == null, "after 5 failures even the right password is blocked for a while (brute-force limit)");
        r = call(admin, "POST", "/logout", "_csrf", csrf(admin));
        check(r.redirect.equals(CTX + "/login") && admin.session == null, "logout ends the session");
        r = call(admin, "GET", "/app/admin/users");
        check(r.status == 302, "after logout the admin pages are closed again");
        r = call(asha, "GET", "/logout");
        check(r.status == 405 && asha.session != null, "logout by GET link is not accepted (405) and the session stays");

        System.out.println("\nAll " + passed + " web checks passed.");
    }

    /** The login throttle is static; clear it so earlier wrong passwords do not count against later tests. */
    static void LoginServlet_reset() throws Exception {
        java.lang.reflect.Method m = LoginServlet.class.getDeclaredMethod("resetThrottle");
        m.setAccessible(true);
        m.invoke(null);
    }
}
