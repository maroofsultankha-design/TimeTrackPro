# TimeTrack Pro

A **time tracking system** with two front ends on one shared core: a **Java Swing desktop app**
(Review 1) and a **Java servlet web app** (Review 2). Users log their work hours and see how
productive they are; administrators manage accounts, review and adjust time logs, generate
reports and configure the working-day policy. All data is stored in MySQL through JDBC.

> **Status:** Review 2 - servlet implementation (filters, listener, sessions, 12 servlets, JSON API) on top of the
> Review 1 structure, database design and JDBC connectivity.

## Features

| Role | What they can do |
|---|---|
| **Admin** | **User management** (create / edit / delete accounts, set roles) - **Time log management** (review, add, adjust, delete any log) - **Reports** (totals, productivity trends, charts, CSV export) - **System configuration** (work hours, break times, daily target) |
| **User** | **Log time** (form or live timer) - **View time logs** (filter by date range and task) - **Productivity tracking** (metrics and graphs) - **Personal reports** (date range and task, CSV export) |

Every action shows a confirmation or error message. Passwords are stored as salted SHA-256 hashes.

## Screenshots

| Login | Admin - users |
|---|---|
| ![Login](docs/screenshots/login.png) | ![Users](docs/screenshots/admin-users.png) |

| Admin - time logs | Admin - reports |
|---|---|
| ![Logs](docs/screenshots/admin-logs.png) | ![Reports](docs/screenshots/admin-reports.png) |

| Admin - settings | User - log time |
|---|---|
| ![Settings](docs/screenshots/admin-settings.png) | ![Log time](docs/screenshots/user-log-time.png) |

| User - my logs | User - productivity |
|---|---|
| ![My logs](docs/screenshots/user-my-logs.png) | ![Productivity](docs/screenshots/user-productivity.png) |

The desktop screenshots are produced by the real screens running on sample data (see *Tests and demo* below).

## Web application (Review 2)

Open `http://localhost:8080/timetrack/` after deploying (see *Run the web app*). Same two roles, same rules, same database as the desktop app.

| Sign-in (error + escaped input) | Admin - users (validation message, form re-filled) |
|---|---|
| ![Login error](docs/screenshots/web/login-error.png) | ![Users error](docs/screenshots/web/admin-users-error.png) |

| Admin - reports (server-drawn SVG charts) | User - log time (live timer) |
|---|---|
| ![Admin reports](docs/screenshots/web/admin-reports.png) | ![Log time](docs/screenshots/web/user-log-time.png) |

| Admin - time logs | User - productivity on a phone |
|---|---|
| ![Admin logs](docs/screenshots/web/admin-logs.png) | ![Mobile](docs/screenshots/web/m-user-productivity.png) |

### Servlet map

| URL | Class | Who | What it does |
|---|---|---|---|
| `/login` | `LoginServlet` | everyone | sign in; new session id + CSRF token; blocks after 5 failures |
| `/logout` | `LogoutServlet` | signed in | ends the session (POST only) |
| `/`, `/app`, `/home` | `HomeServlet` | signed in | redirects to the role's first page |
| `/app/admin/users` | `UsersServlet` | admin | create, edit, delete accounts |
| `/app/admin/logs` | `AdminLogsServlet` | admin | review, add, adjust, delete any log |
| `/app/admin/reports` | `AdminReportServlet` | admin | team or per-user report with charts |
| `/app/admin/settings` | `SettingsServlet` | admin | work hours, break times, daily target |
| `/app/user/log` | `LogTimeServlet` | user | log hours by form or live timer |
| `/app/user/logs` | `MyLogsServlet` | user | own logs with filters |
| `/app/user/productivity` | `ProductivityServlet` | user | 7 / 30 / 90 day metrics and charts |
| `/app/user/report` | `PersonalReportServlet` | user | personal report |
| `/app/export.csv` | `ExportServlet` | signed in | CSV download (users get only their own rows) |
| `/api/summary` | `ApiServlet` | signed in | JSON totals and chart data |
| `/error` | `ErrorServlet` | everyone | friendly 403 / 404 / 500 page |

Supporting classes: `BaseServlet` (template method for every page servlet), `AuthFilter` (login, role and CSRF check),
`EncodingFilter` (UTF-8 and security headers), `AppContextListener` (start-up and shut-down), `Page` (shared layout),
`Html` (escaping), `Charts` (SVG), `Filters`, `FilterForm`, `ReportHtml`.

### Security built in
| Risk | Protection | Checked by |
|---|---|---|
| Opening pages without signing in | `AuthFilter` redirects to `/login` (401 for `/api`) | `WebCheck` |
| User opening admin pages | role check in `AuthFilter` -> 403 | `WebCheck` |
| Forged form posts (CSRF) | random token per session, required on every POST | `WebCheck` |
| Script injection (XSS) | every value goes through `Html.esc` before it reaches a page | `WebCheck` |
| SQL injection | `PreparedStatement` with `?` placeholders in every DAO | by design (the web tests use in-memory data, so run a manual check against MySQL) |
| Session fixation | old session is invalidated at login | `WebCheck` |
| Password guessing | 5 failed logins -> 5 minute block | `WebCheck` |
| Logging time for someone else | user id always comes from the session, never from the form | `WebCheck` |
| Excel formula injection in CSV | cells starting with `= + - @` are neutralised | `WebCheck` |

## Tech stack
Java 17+ | Swing | **Servlet API 4.0 (Tomcat 9)** | JDBC | MySQL 8 | Maven (optional)

## Project structure
```
TimeTrackPro/
├── README.md
├── pom.xml                       Maven build (packaging: war)
├── build-war.sh / build-war.bat  builds target/timetrack.war without Maven
├── sql/schema.sql                tables + first admin account
├── sql/sample_data.sql           optional demo users and logs
├── config/db.properties.example  connection settings template
├── lib/                          put the MySQL connector jar here
├── docs/screenshots/             desktop screenshots; web/ holds the web ones
└── src/
    ├── main/webapp/              WEB-INF/web.xml, css/style.css, js/app.js
    ├── main/java/com/timetrack/
    │   ├── Main.java             entry point
    │   ├── AppContext.java       wires DAOs and services together
    │   ├── model/                BaseEntity, User, Role, TimeLog, SystemSettings, Trackable
    │   ├── dao/                  GenericDAO<T>, UserDAO, TimeLogDAO, SettingsDAO
    │   ├── db/                   DBConnection (singleton), ConnectionCheck
    │   ├── service/              AuthService, UserService, TimeLogService,
    │   │                         SettingsService, ReportService, TimerService (thread)
    │   ├── ui/                   Swing: LoginFrame, Admin/User dashboards, panels, charts, Theme
    │   ├── web/                  servlets, filters, listener, page layout, SVG charts
    │   ├── exception/            DatabaseException, ValidationException, ...
    │   └── util/                 PasswordUtil, TimeUtil
    └── test/java/com/timetrack/  SelfCheck (logic), WebCheck (servlets), ScreenshotDemo (Swing screens)
```

Layers: **UI (Swing screens or servlets) -> Service -> DAO -> Database**. The UI never touches JDBC; services hold the
rules (validation, overlap detection, reports); DAOs hold only SQL. Because both front ends call the same services,
the web app has exactly the same business rules as the desktop app.

## Database design

```
users 1 ──< time_logs        system_settings (key / value)
```

| Table | Columns |
|---|---|
| `users` | `user_id` PK, `name`, `email` UNIQUE, `password_hash`, `role` (ADMIN/USER), `created_at` |
| `time_logs` | `log_id` PK, `user_id` FK (cascade delete), `log_date`, `start_time`, `end_time`, `hours`, `task_description` |
| `system_settings` | `setting_key` PK, `setting_value` (work_start, work_end, daily_hours, break_start, break_minutes) |

## Setup

**Requirements:** JDK 17 or newer, MySQL 8, the MySQL Connector/J jar, and for the web app **Apache Tomcat 9.x** (not 10+, which uses `jakarta.servlet` instead of `javax.servlet`).

1. **Create the database**
   ```bash
   mysql -u root -p < sql/schema.sql
   mysql -u root -p timetracker < sql/sample_data.sql     # optional demo data
   ```
2. **Add the driver:** download *mysql-connector-j-8.x.jar* from
   <https://dev.mysql.com/downloads/connector/j/> and put it in `lib/`.
3. **Configure the connection:** copy `config/db.properties.example` to the project root as
   `db.properties` and enter your MySQL user and password.

## Run the web app (Review 2)

1. Do the *Setup* steps above (database + connector jar in `lib/`).
2. Put your database settings where the server can find them. Choose **one**:
   * copy `config/db.properties.example` to `src/main/resources/db.properties` and edit it **before building** (it is git-ignored), or
   * set the environment variable `TIMETRACK_CONFIG` to the full path of a `db.properties` file, or
   * start Tomcat with `-Dtimetrack.config=/full/path/db.properties`.
3. Build the WAR - either way produces `target/timetrack.war`:
   ```bash
   mvn package                                                     # with Maven
   ./build-war.sh /path/to/apache-tomcat-9.x/lib/servlet-api.jar   # without Maven (Windows: build-war.bat "C:\...\servlet-api.jar")
   ```
4. Copy `timetrack.war` into Tomcat's `webapps/` folder and start Tomcat (`bin/startup.sh` or `bin/startup.bat`).
5. Open <http://localhost:8080/timetrack/> and sign in (`admin@timetrack.com` / `admin123`).

`mvn jetty:run` also starts the app at the same address without installing Tomcat.

## Run the desktop app (Review 1)

```bash
# compile (Windows: replace ':' with ';' and '/' with '\')
javac -cp "lib/*" -d out $(find src/main -name "*.java")

# check the database connection
java -cp "out:lib/*" com.timetrack.db.ConnectionCheck

# start the application
java -cp "out:lib/*" com.timetrack.Main
```
Or with Maven: `mvn compile exec:java`.

**First sign-in:** `admin@timetrack.com` / `admin123` (change it afterwards).
With the demo data: `asha@timetrack.com` and `rohan@timetrack.com`, password `user123`.

## Tests and demo (no database, no Tomcat needed)

```bash
# SERVLET_API = a servlet-api 4.0 jar, e.g. Tomcat 9's lib/servlet-api.jar
javac -cp "lib/*:$SERVLET_API" -d out $(find src/main/java -name "*.java")
javac -cp "out:$SERVLET_API" -d out-test src/test/java/com/timetrack/*.java

# 60 web checks: a small fake servlet container runs the real filters and servlets
java -cp "out:out-test:$SERVLET_API" com.timetrack.WebCheck [folder-to-save-rendered-pages]

# business-rule checks (validation, overlap detection, report maths)
java -ea -cp "out:out-test:$SERVLET_API" com.timetrack.SelfCheck

# open the real Swing screens on in-memory sample data and save screenshots
java -cp "out:out-test:$SERVLET_API" com.timetrack.ScreenshotDemo docs/screenshots
```

## Where the course concepts are used

| Concept | Where |
|---|---|
| Inheritance, abstract class | `BaseEntity` -> `User`, `TimeLog`; `BaseDashboard` -> `AdminDashboard`, `UserDashboard` |
| Interfaces, polymorphism | `Trackable`, `GenericDAO<T>`, `Refreshable`; overridden `getSummary()` |
| Exception handling | `DatabaseException`, `ValidationException`, `AuthenticationException`, `InvalidTimerStateException` |
| Collections and generics | `List<TimeLog>`, `TreeMap`, `LinkedHashMap`, streams and collectors in `ReportService`; `GenericDAO<T>` |
| Multithreading and synchronization | `TimerService implements Runnable` with `synchronized` state methods; UI updates via `invokeLater` |
| Database operation classes | `UserDAO`, `TimeLogDAO`, `SettingsDAO` (full CRUD) |
| JDBC | `DBConnection` (one connection per thread), `PreparedStatement` everywhere, transaction in `SettingsDAO.save` |
| Servlets | `HttpServlet` with `doGet`/`doPost`, `@WebServlet` URL mapping, `web.xml` (sessions, error pages, welcome file) |
| Filters and listener | `AuthFilter`, `EncodingFilter`, `AppContextListener` (`ServletContextListener`) |
| Sessions | `HttpSession` for the signed-in user, CSRF token, flash messages and the live timer |
| Design patterns | template method (`BaseServlet`), Post-Redirect-Get, front-gate filter, dependency wiring in `AppContext` |

## Team
| Team member |
|---|
| Arjun |
| Maroof Sultan |
| Aman Jha |
| Ajay Goud |

GitHub: <https://github.com/maroofsultankha-design/TimeTrackPro>
