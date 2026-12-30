# Backend Summary

The backend is a REST API where team members log their work as activities, leaders review them, and approved work earns points that feed dashboards and monthly reports.

Related: [ERD](ERD.md) · [API contract](API_CONTRACT.md) · [How to run](../README.md) · [UI/UX design](https://www.figma.com/make/Wk5ENERexdE0dfzio4aLT9/Team-Activity-Portal)

## Stack

| Area | Technology |
|---|---|
| Language and framework | Java 17, Spring Boot 3.2.5 |
| Database | MySQL 8, Spring Data JPA (Hibernate) |
| Security | Spring Security, JWT (jjwt 0.12.5), BCrypt |
| Real time | Spring WebSocket, STOMP, SockJS |
| Mapping and boilerplate | MapStruct 1.5.5, Lombok |
| API docs | springdoc-openapi 2.5.0 (Swagger UI) |
| Build and tests | Maven wrapper, JUnit 5, Mockito |

## Structure

Everything is under `backend/src/main/java/com/intern/team_activity_portal/`:

| Package | Contents |
|---|---|
| `controller` | REST endpoints |
| `Service` | Business rules and permission checks |
| `Repositories` | Spring Data repositories and JPQL queries |
| `Entity`, `Enum` | Database model |
| `Dto`, `Mapper` | Request and response objects, and their conversion to and from entities |
| `Security` | JWT creation and filter, WebSocket access checks, user loading, first super admin |
| `Config` | URL security rules, CORS, WebSocket, OpenAPI, paging, demo data |
| `Exception` | Custom exceptions and the global error handler |
| `Aspect` | Logs the run time of every service method |

A request passes through the JWT filter, the URL role rules in `SecurityConfig`, the controller, the service (finer permission checks), then the repository.

## Roles

| Role | Can do |
|---|---|
| `DEVELOPER` | Log and submit their own activities; see their own dashboard and report |
| `CHAPTER_LEADER` | The same, plus log for, review and report on the squads they lead |
| `TEAM_LEADER` | Manage users, squads and activity types; review and report on everything |
| `SUPER_ADMIN` | Everything a team leader can do, plus manage team leaders |

## Activity lifecycle

```mermaid
stateDiagram-v2
    [*] --> DRAFT: save
    [*] --> PENDING_REVIEW: save and submit
    DRAFT --> PENDING_REVIEW: submit
    REJECTED --> PENDING_REVIEW: resubmit
    PENDING_REVIEW --> APPROVED: approve
    PENDING_REVIEW --> MODIFIED_APPROVED: edit and approve
    PENDING_REVIEW --> REJECTED: reject
    PENDING_REVIEW --> DRAFT: send back with changes
    APPROVED --> [*]
    MODIFIED_APPROVED --> [*]
```

- Points are `duration × activity type weight`. Only `APPROVED` and `MODIFIED_APPROVED` count in points.
- When a team leader or super admin submits, the activity goes straight to `APPROVED`.
- Creating, updating, submitting and reviewing each add a row to `activity_logs`.
- Submissions, reviews, squad changes and new users create notifications, which are stored and pushed over WebSocket.

## Configuration

[`application.properties`](../backend/src/main/resources/application.properties); any property can be overridden with an environment variable.

| Property | Environment variable | Purpose |
|---|---|---|
| `spring.datasource.url` | `SPRING_DATASOURCE_URL` | Defaults to `localhost:3306/team_activity_portal_db` |
| `spring.datasource.username` | `YOUR_DB_USERNAME` | Defaults to `root` |
| `spring.datasource.password` | `YOUR_DB_PASSWORD` | |
| `jwt.secret` | `JWT_SECRET` | Base64 key, at least 32 bytes once decoded. If it is not set, a key is generated and kept in the file below. |
| `jwt.secret-file` | `JWT_SECRET_FILE` | Where the generated key is kept. Defaults to `.jwt-secret` in the folder the backend starts from; Git ignores it. |
| `app.cors.allowed-origins` | `APP_CORS_ALLOWED_ORIGINS` | Defaults to ports 4200 and 3000 on localhost |
| `app.pagination.default-size` | `APP_PAGINATION_DEFAULT_SIZE` | Defaults to 10 |
| `app.seed.database` | `APP_SEED_DATABASE` | `true` **wipes the database** and loads demo data on every start |

If there is no super admin at startup, [`SuperAdminSeeder`](../backend/src/main/java/com/intern/team_activity_portal/Security/SuperAdminSeeder.java) creates one.

## Tests

From `backend/`:

```powershell
.\mvnw.cmd test
```

`TeamActivityPortalApplicationTests` starts the whole application, so it connects to the configured MySQL database. To run only the tests that need no database:

```powershell
.\mvnw.cmd test "-Dtest=!TeamActivityPortalApplicationTests"
```

## Design decisions

- **The sign-in page lists all accounts.** This is an internal application, so users pick their account instead of typing an email. `GET /auth/users/list` is public for this reason; keep the application on the internal network.
- **Any signed-in user can read any activity and its logs.** This is intentional, as this is an internal application.

## Known issues

1. **Deactivating a user does not end their current session.** They cannot sign in again, but a token they already have keeps working on the REST API until it expires (up to 10 hours).
