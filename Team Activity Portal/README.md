# Team Activity Portal

A web portal where team members log their daily work, leaders review it, and approved work turns into points, dashboards and monthly reports.

- **Backend:** Java 17, Spring Boot 3.2.5, MySQL 8
- **Frontend:** Angular 18, Tailwind CSS
- **UI/UX design:** [Team Activity Portal on Figma](https://www.figma.com/make/Wk5ENERexdE0dfzio4aLT9/Team-Activity-Portal)

```
Team Activity Portal/
├── backend/     Spring Boot REST API
├── frontend/    Angular application
├── docs/        Project documentation
└── docker-compose.yml
```

## Documentation

| Document | Contents |
|---|---|
| [Backend summary](docs/BACKEND_SUMMARY.md) | Structure, roles, activity lifecycle, configuration, tests, known issues |
| [API contract](docs/API_CONTRACT.md) | Every endpoint with its roles, request and response |
| [ERD](docs/ERD.md) | Database tables and relationships |
| [UI/UX design](https://www.figma.com/make/Wk5ENERexdE0dfzio4aLT9/Team-Activity-Portal) | Screens and prototype on Figma |

## Run with Docker

The quickest way to run everything. It needs only Docker Desktop.

```powershell
Copy-Item .env.example .env
```

Set your own passwords in `.env`, then start the project:

```powershell
docker compose up --build -d
```

Open <http://localhost:4200>. The first start takes a few minutes. If port 4200 or 8080 is in use, change `FRONTEND_PORT` or `BACKEND_PORT` in `.env`.

To load the [demo data](#demo-data-optional), set `SEED_DATABASE=true` in `.env`. It resets all data on every backend start.

Stop it with `docker compose down`. The data is kept; add `-v` to delete it.

## Run without Docker

You need:

- JDK 17, with `JAVA_HOME` pointing to it
- MySQL 8 on port 3306
- Node.js 18.19+, 20.11+ or 22+

Maven is not needed; the backend includes the Maven wrapper.

### Backend

The commands are for PowerShell and start from the `Team Activity Portal` folder.

1. Create the database in MySQL. The tables are created automatically on the first start.

   ```sql
   CREATE DATABASE team_activity_portal_db;
   ```

2. Set your database login for this terminal:

   ```powershell
   $env:YOUR_DB_USERNAME = "root"
   $env:YOUR_DB_PASSWORD = "your-password"
   ```

3. Start the API:

   ```powershell
   cd backend
   .\mvnw.cmd spring-boot:run
   ```

   On macOS or Linux, use `export NAME=value` and `./mvnw spring-boot:run`.

The API runs on <http://localhost:8080>, with Swagger UI at <http://localhost:8080/swagger-ui.html>.

### Frontend

In a second terminal, from the `Team Activity Portal` folder:

```powershell
cd frontend
npm install
npm start
```

Open <http://localhost:4200>. The backend addresses (`apiUrl` and `wsUrl`) are set in `frontend/src/environments/`.

## First sign-in

On the first start, the backend creates a super admin, `superadmin@fawry.com`. Its initial password is in [`SuperAdminSeeder.java`](backend/src/main/java/com/intern/team_activity_portal/Security/SuperAdminSeeder.java); change it after signing in.

### Demo data (optional)

> **Warning:** this deletes the existing users, squads and activities every time the backend starts. Use it only on an empty or throwaway database.

```powershell
$env:APP_SEED_DATABASE = "true"
.\mvnw.cmd spring-boot:run
```

Once the data is loaded, stop the backend and run `Remove-Item Env:APP_SEED_DATABASE` before starting it again.

All demo accounts use the password `123456`:

| Role | Email |
|---|---|
| Super admin | `superadmin@portal.com` |
| Team leader | `tl1@portal.com`, `tl2@portal.com` |
| Chapter leader | `cl.growth@portal.com`, `cl.loyalty@portal.com`, `cl.invest@portal.com`, `cl.prepaid@portal.com` |
| Developer | `dev1@portal.com` to `dev10@portal.com` |

## Build

| Part | Command | Output |
|---|---|---|
| Backend | `.\mvnw.cmd package` in `backend/` | `backend/target/*.jar` |
| Frontend | `npm run build` in `frontend/` | `frontend/dist/frontend/` |

The backend build runs [the tests](docs/BACKEND_SUMMARY.md#tests), one of which needs the database. Add `-DskipTests` to build without them.

## Troubleshooting

| Problem | Fix |
|---|---|
| `Access denied for user` | Check `YOUR_DB_USERNAME` and `YOUR_DB_PASSWORD` in the same terminal that starts the backend. |
| `Unknown database` | Create the database (step 1). |
| `Port 8080 was already in use` | Stop the other program. The frontend expects port 8080. |
| The browser reports a CORS error | Open the frontend on port 4200, or set `APP_CORS_ALLOWED_ORIGINS`. |
| Every request returns 403 | The token is missing or older than 10 hours. Sign in again. |
