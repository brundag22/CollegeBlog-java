# College Blog Application

A role-based academic portal for teachers and students: study-material
distribution, assignment submissions with review, timed quizzes with
analytics, and attendance tracking — in one Spring Boot application.

## Features

### Teacher
- Secure login (BCrypt, role-based access, CSRF-protected forms)
- Upload and manage study notes (PDF/DOC/DOCX/TXT/PPT/PPTX/ZIP/images, unique stored filenames)
- Post assignments; review student file submissions with marks + feedback
- Create multi-question quizzes on one page: subjects, deadlines, timers,
  attempt limits, question/option shuffling, negative marking, publish/unpublish
- CSV bulk import of questions with a per-row error report
- Reusable question bank (clone any question into another quiz)
- Analytics per quiz and per subject: attempts, average/highest/lowest/median,
  score-distribution chart, per-question accuracy, most-missed questions,
  difficulty vs performance, Bloom-level and CO-wise attainment
  (configurable threshold), ranked students, CSV export
- Mark attendance by date + subject (duplicates blocked)

### Student
- Self-registration (USN/branch/semester), then login with role redirect
- Download notes; view assignments and submit files
- Take published, currently-open quizzes only, with a **server-enforced**
  countdown, autosave, resume-after-refresh, submit confirmation and
  double-submit protection; per-question result review with explanations
  (when the teacher enables it)
- Personal analytics: attempt history, score trend, strong/weak COs,
  class-average comparison (no other students' names shown)
- Attendance history with overall + per-subject percentage and a
  low-attendance warning (default threshold 75%)

## Technology Stack

* Java 17, Spring Boot **4.1.2** (Spring Security 7.1.2)
* Spring MVC + Thymeleaf (Bootstrap 5, Chart.js via CDN), vanilla JS
* Spring Data JPA / Hibernate, Flyway migrations, MySQL 8 (runtime), H2 (tests)
* Maven wrapper, JaCoCo coverage

## Setup

### Prerequisites
* JDK 17+
* MySQL 8 on port 3306 (tests do **not** need MySQL — they use H2)

### Environment variables

| Variable | Default | Purpose |
|---|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/college_blog_db?createDatabaseIfNotExist=true&...` | JDBC URL |
| `DB_USERNAME` | `root` | DB user |
| `DB_PASSWORD` | *(empty)* | DB password |
| `TEACHER_INVITE_CODE` | *(empty = teacher registration disabled)* | Invite code teachers must enter when registering |
| `ADMIN_USERNAME` / `ADMIN_PASSWORD` / `ADMIN_EMAIL` | *(empty = no admin seeded)* | One admin is created on startup from these |
| `UPLOAD_DIR` | `uploads` | Where uploaded files are stored |
| `ATTENDANCE_LOW_THRESHOLD` | `75` | Low-attendance warning % |
| `ANALYTICS_THRESHOLD` | `60` | Bloom/CO attainment threshold % |

PowerShell example:

```powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "your-password"
$env:TEACHER_INVITE_CODE = "college-2026-invite"
$env:ADMIN_USERNAME = "admin"
$env:ADMIN_PASSWORD = "change-me-strong-password"
```

There are **no demo accounts**. Students register at `/register`; teachers
register with the invite code above; the admin comes only from the env vars.

### Run

```text
git clone https://github.com/brundag22/CollegeBlog.git
cd CollegeBlog-java
./mvnw spring-boot:run
```

Open http://localhost:8080 — you will see the login page.

### Test & coverage

```text
./mvnw clean verify
```

Tests run on H2 via the `test` profile and never touch MySQL.
Coverage report: `target/site/jacoco/index.html`.
CI (`.github/workflows/ci.yml`) runs the same command on Java 17.

## Architecture

```mermaid
flowchart LR
    Browser -->|Thymeleaf + JS| Controllers
    Controllers --> Services
    Services --> Repositories
    Repositories -->|JPA/Hibernate| MySQL
    Controllers -->|uploads/downloads| FileStorageService
    FileStorageService --> Disk[uploads/notes<br/>uploads/submissions]
    Security[Spring Security<br/>BCrypt, CSRF, roles] --> Controllers
```

Packages (unchanged layout, plus `service/` and `dto/`):
`config` (security, seeders, migration) · `controller` · `entity` ·
`repository` · `service` (registration, grading, quizzes, attempts,
analytics, file storage, current user) · `dto` (form objects).

## Security & design decisions

- **Real authentication:** Spring Security filter chain; `/teacher/**` =
  TEACHER/ADMIN, `/student/**` = STUDENT, `/admin/**` = ADMIN — enforced
  server-side on every GET **and** POST. BCrypt passwords; the `User` entity
  is never stored in the session (principal username → DB lookup).
- **Legacy passwords:** hash-on-first-login — an old plaintext password that
  matches once is immediately re-hashed with BCrypt and saved. No forced
  reset, and plaintext does not survive a successful login.
- **Teacher registration by invite code** (env-configured, rotatable) rather
  than an admin-approval queue: one shared secret the HOD distributes is
  enough for a college deployment and avoids a pending-approvals workflow
  before the first real users exist.
- **Single-table `User`:** role-discriminated nullable columns
  (student USN/branch/semester, teacher department) instead of JOINED
  inheritance — simpler queries and constraints for three roles.
- **Quiz engine:** grading is one pure service (`QuizGradingService`) —
  unanswered = 0, proportional credit for correct picks in multi-correct,
  one negative-marking penalty per question with a wrong pick. Timers are
  enforced on the server (`startedAt + timeLimitMinutes`); autosave posts
  to the server, so refreshing the page resumes the same attempt.
- **Uploads:** extension allow-list, size limit messages, UUID stored
  filenames under a configured directory, and downloads resolved by id +
  stored name with path-traversal guards.
- **Schema evolution with Flyway:** Hibernate runs with `ddl-auto=validate`
  (it never changes the schema); Flyway (Boot-managed 12.4.0) owns it via
  versioned migrations in `src/main/resources/db/migration` (V1 legacy
  schema → V6 current schema). V4 is a pure-SQL data migration copying
  legacy quizzes/results into the new model before V5 drops the legacy
  columns and the old `quiz_results` table — guarded by `NOT EXISTS`, and
  covered by `FlywayMigrationTest`.
- **Aggregation in services, not templates:** all statistics are computed
  in `AnalyticsService` and unit-tested with fixed sample data.

## Existing-data migration

On first startup with an existing pre-Flyway MySQL database, Flyway
baselines it at V1 (the original Hibernate-created schema), then applies
V2–V6: new columns/tables are added, each legacy single-question quiz row
becomes a published quiz with one question, each legacy `quiz_results`
row (0/100) becomes a submitted `Attempt` with the equivalent marks, and
only then are the legacy columns/table dropped. Migrations are recorded
in `flyway_schema_history`, so re-running is a no-op. Fresh databases run
V1–V6 from scratch. Demo users `teacher`/`student` are no longer seeded;
register real accounts (their old plaintext passwords still work once via
hash-on-first-login, then change them).

## Screenshots

Captured from the running app (throwaway H2 database, demo data):

| Login | Registration |
|---|---|
| ![Login](docs/screenshots/01-login.png) | ![Register](docs/screenshots/02-register.png) |

| Teacher dashboard | Quiz editor |
|---|---|
| ![Teacher dashboard](docs/screenshots/03-teacher-dashboard.png) | ![Quiz editor](docs/screenshots/04-quiz-editor.png) |

| Teacher quizzes | Student quizzes |
|---|---|
| ![Teacher quizzes](docs/screenshots/05-teacher-quizzes.png) | ![Student quizzes](docs/screenshots/06-student-quizzes.png) |

| Taking a quiz | Quiz result |
|---|---|
| ![Taking a quiz](docs/screenshots/07-student-quiz-take.png) | ![Quiz result](docs/screenshots/08-quiz-result.png) |

| Teacher analytics | Student analytics |
|---|---|
| ![Teacher analytics](docs/screenshots/09-teacher-analytics.png) | ![Student analytics](docs/screenshots/10-student-analytics.png) |

## Known limitations

- Flyway migrations are written to run on both MySQL (production) and
  H2-MySQL-mode (tests); untested database-specific SQL should be avoided
  in future migrations — add a `FlywayMigrationTest`-style check when in doubt.
