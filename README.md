# LetsTeam

Student Project Team Management System - Enterprise Java course project.

Teachers publish project topics (description, deadline, minimum/maximum team size).
Students register, browse projects, create teams, request to join teams, answer
invitations, and unassigned students can be allocated into valid teams by the teacher.

## Technology stack (mandatory)

| Layer | Technology |
|---|---|
| Language | Java 21 |
| Web layer | Jakarta Servlets 6.0, JSP 3.1, JSTL 3.0 |
| Data access | JDBC (`PreparedStatement`, try-with-resources) |
| Database | MySQL 8.x (development here: MariaDB 11.x, same JDBC driver) |
| Server | Apache Tomcat 10.1 |
| Build | Maven (WAR packaging) |
| Front end | HTML, CSS, small amount of plain JavaScript |
| Architecture | MVC - Servlet = controller, POJO/DAO = model, JSP = view |

No Spring, no React, no Node.js, no Firebase and no Supabase anywhere in the project.

## Project structure

```
LetsTeam/
├── pom.xml                      Maven WAR project
├── verify.sh                    build + test script (used as the project check)
├── db/
│   ├── schema.sql               tables (users, projects, teams, ...)
│   └── seed.sql                 demo teacher + two sample projects
├── src/main/java/com/letsteam/
│   ├── model/                   POJO classes and the Role enum
│   ├── dao/                     interfaces + JDBC implementations
│   ├── service/                 business rules (team sizes, allocation, ...)
│   ├── controller/              servlets (one per user action)
│   ├── filter/                  encoding, authentication, role, CSRF filters
│   └── util/                    Db (JDBC), PasswordUtil (PBKDF2)
├── src/main/resources/
│   └── db.properties            database configuration
├── src/main/webapp/
│   ├── WEB-INF/web.xml          Servlet 6.0 descriptor
│   ├── WEB-INF/views/*.jsp      JSP views (not reachable directly)
│   └── css/style.css            stylesheet
└── src/test/java/com/letsteam/  JUnit 5 tests
```

## 1. Database setup

Create the schema and the seed data (this also creates the demo teacher):

```bash
mysql -u root -p < db/schema.sql
mysql -u root -p < db/seed.sql
```

Then create the application user the app connects with:

```sql
CREATE USER 'letsteam'@'localhost' IDENTIFIED BY 'letsteam_pw';
GRANT ALL PRIVILEGES ON letsteam.* TO 'letsteam'@'localhost';
FLUSH PRIVILEGES;
```

## 2. Configuration

`src/main/resources/db.properties` is the single configuration file:

```properties
db.url=jdbc:mysql://127.0.0.1:3306/letsteam?useUnicode=true&characterEncoding=UTF-8&serverTimezone=UTC&useSSL=false&allowPublicKeyRetrieval=true
db.user=letsteam
db.password=letsteam_pw
db.driver=com.mysql.cj.jdbc.Driver
```

For your own MySQL installation either edit this file and rebuild, or set the
environment variables `LETSTEAM_DB_URL`, `LETSTEAM_DB_USER` and
`LETSTEAM_DB_PASSWORD`, which take precedence over the file.

## 3. Build and test

```bash
bash verify.sh             # standard check: build + JUnit tests + WAR
mvn clean package          # runs the JUnit tests, then builds target/LetsTeam.war
mvn clean package -DskipTests   # build only
```

The JUnit tests connect to the database configured in `db.properties`, so the
database must be running when `verify.sh` is executed.

## 4. Deploy to Apache Tomcat 10.1

```bash
# option A (recommended): application at the server root
cp target/LetsTeam.war "$CATALINA_HOME/webapps/ROOT.war"

# option B: application in its own context
cp target/LetsTeam.war "$CATALINA_HOME/webapps/LetsTeam.war"

"$CATALINA_HOME/bin/startup.sh"
```

Open <http://localhost:8080/> (option A) or <http://localhost:8080/LetsTeam/>
(option B). Both deployments were verified with this WAR on Apache Tomcat 10.1.62.

The WAR uses the Jakarta EE 10 namespace (`jakarta.servlet.*`), so it needs
Tomcat 10.1 or newer - it will not run on Tomcat 9.

## 5. Demo accounts

| Role | Email | Password |
|---|---|---|
| Teacher (seeded) | `teacher@letsteam.edu` | `Teacher123!` |

**Teachers cannot register themselves** - teacher accounts are created by the
department through `db/seed.sql`. Students register through the web application.

## 6. Diagnostic page

`/status` shows the JDBC URL, the database version and the row count of every table.
It is read-only and useful while developing.

## 7. Pages and routes

Every page is a servlet that forwards to a JSP in `WEB-INF/views`, so the JSP files
cannot be opened directly.

| Path | Methods | Who | Purpose |
|---|---|---|---|
| `/` , `/home` | GET | everyone | Landing page with login/register links |
| `/register` | GET, POST | visitors | Student registration (teachers cannot register) |
| `/login` | GET, POST | visitors | Sign in as student or teacher |
| `/logout` | POST | signed in | End the session |
| `/dashboard` | GET | signed in | Role-specific start page |
| `/projects` | GET | students | Browse open projects |
| `/teams` | GET, POST | students | Teams of a project, create a team, request to join |
| `/requests` | POST | students | Leader approve/reject, student accept/decline |
| `/my-team` | GET | students | Own team and pending requests |
| `/teacher/projects` | GET, POST | teachers | List/create own projects, run random allocation |
| `/teacher/teams` | GET | teachers | Teams and members of an owned project |
| `/status` | GET | everyone | Diagnostic page (JDBC URL, DB version, row counts) |

### Status codes

Every error is rendered by `WEB-INF/views/error.jsp`, mapped in `web.xml`.

| Situation | Response |
|---|---|
| URL that no servlet is mapped to | 404 "Page not found" |
| Protected page opened without a session | 302 to `/login?next=...`, then back to the page after signing in |
| Page opened by the wrong role (for example a teacher on `/teams`) | 403 "Access denied" |
| Missing or invalid form value | 400 with the message written by the servlet |
| Unexpected server error | 500 with a generic message, no stack trace |

## 8. Build phases

| Phase | Content | Status |
|---|---|---|
| 0 | Maven project, schema, seed, configuration, landing page, JDBC foundation | done |
| 1 | Student registration, login/logout, sessions, role-based access | done |
| 2 | Teacher creates projects, students browse projects | done |
| 3 | Create team, join requests, leader approve/reject, student accept/decline | done |
| 4 | Random allocation of unassigned students | done |
| 5 | Teacher view of teams and members | done |
| 6 | Tests, input validation hardening, final verification | done |
