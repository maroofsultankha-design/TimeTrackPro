# TimeTrack Pro

A Java Swing desktop application for tracking time spent on projects and tasks.
Users start, pause and stop a timer against a task; every session is stored in a MySQL
database and summarised in daily, weekly and per-project reports.

> **Status:** Review 1 - project structure, database design, JDBC connectivity and UI design.

## Features
- Register / sign in (passwords stored as salted SHA-256 hashes)
- Create and delete **projects**; add, complete and delete **tasks**
- Live **timer** (Start / Pause / Resume / Stop) running on its own thread
- Every session saved to MySQL; **reports** by day, week and project plus full session history
- Responsive layout (resizable window, weighted columns, split panes)

## Screenshots
| Login | Tracker |
|---|---|
| ![Login](docs/screenshots/login.png) | ![Tracker](docs/screenshots/tracker.png) |

| Reports | Tracker at minimum window size |
|---|---|
| ![Reports](docs/screenshots/reports.png) | ![Small](docs/screenshots/tracker_small.png) |

## Tech stack
Java 17+ | Swing | JDBC | MySQL 8 | Maven (optional)

## Project structure
```
TimeTrackPro/
├── README.md
├── pom.xml                      Maven build (optional)
├── sql/schema.sql               database schema
├── config/db.properties.example connection settings template
├── lib/                         put the MySQL connector jar here
├── docs/screenshots/
└── src/main/java/com/timetrack/
    ├── Main.java                entry point
    ├── model/                   BaseEntity, User, Project, Task, TimeEntry, Trackable
    ├── dao/                     GenericDAO<T>, UserDAO, ProjectDAO, TaskDAO, TimeEntryDAO
    ├── db/                      DBConnection (singleton), ConnectionCheck
    ├── service/                 AuthService, TimerService (thread), ReportService
    ├── exception/               DatabaseException, AuthenticationException, InvalidTimerStateException
    ├── util/                    PasswordUtil, TimeUtil
    └── ui/                      Theme, LoginFrame, DashboardFrame, ProjectPanel, TaskPanel, TimerPanel, ReportPanel
```

## Architecture
`UI (Swing)  ->  Service (business rules, timer thread)  ->  DAO (JDBC / SQL)  ->  MySQL`

## Database design
`users 1 --- N projects 1 --- N tasks 1 --- N time_entries` (foreign keys with `ON DELETE CASCADE`).
Full DDL in [`sql/schema.sql`](sql/schema.sql).

## Prerequisites
1. JDK 17 or newer (`java -version`)
2. MySQL Server 8.x running locally
3. MySQL Connector/J jar ([download](https://dev.mysql.com/downloads/connector/j/)) copied into `lib/`

## Setup
```bash
# 1. create the database and tables
mysql -u root -p < sql/schema.sql

# 2. configure the connection
cp config/db.properties.example db.properties      # Windows: copy config\db.properties.example db.properties
#    then edit db.properties and set db.user / db.password
```

## Build and run

**Command line (Linux / macOS)**
```bash
mkdir -p out
javac -d out $(find src -name "*.java")
java -cp "out:lib/*" com.timetrack.Main
```

**Command line (Windows)**
```bat
mkdir out
dir /s /b src\*.java > sources.txt
javac -d out @sources.txt
java -cp "out;lib/*" com.timetrack.Main
```

**Maven**
```bash
mvn compile exec:java
```

**IDE (IntelliJ / Eclipse):** open the folder as a project, add the Connector/J jar as a library,
mark `src/main/java` as the source root and run `com.timetrack.Main`.

### Check the database connection only
```bash
java -cp "out:lib/*" com.timetrack.db.ConnectionCheck
```
Expected output: `SUCCESS: connected to jdbc:mysql://localhost:3306/timetracker`

## Concepts demonstrated (marking rubric)
| Topic | Where |
|---|---|
| Inheritance / abstraction | `BaseEntity` -> `User`, `Project`, `Task` |
| Interfaces | `Trackable`, `GenericDAO<T>` |
| Polymorphism | overridden `getSummary()` and `toString()` in every entity |
| Exception handling | custom `DatabaseException`, `AuthenticationException`, `InvalidTimerStateException` |
| Collections & generics | `GenericDAO<T>`, `List<TimeEntry>`, `TreeMap`/`LinkedHashMap` totals in `ReportService` |
| Multithreading & synchronization | `TimerService implements Runnable`; `synchronized` state methods; UI updates via `SwingUtilities.invokeLater` |
| Database operation classes | one DAO per table |
| JDBC | `DBConnection` singleton and `PreparedStatement` in every DAO |

## Roadmap (after Review 1)
- Edit task / project names, session notes and manual time entries
- CSV export of reports and a simple bar chart
- Unit tests for `ReportService` and `TimerService`

## 👥 Team Members

* **Arjun** – Project Leader
* **Maroof Sultan** – Team Member
* **Aman Jha** – Team Member
* **Ajay Goud** – Team Member
