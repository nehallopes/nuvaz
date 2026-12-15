# Nuvaz

Nuvaz is a candidate-centric job-search workspace. Its current application combines a React frontend, a Spring Boot REST API, and PostgreSQL persistence. The product is being developed around helping candidates discover opportunities, organize applications, and manage the job-search process from one place.

> **Project status:** Active development. This README documents the codebase and workflows currently described in the project files and development context. It does not imply that every planned AI capability, ATS integration, or production deployment is complete.

## Contents

- [Product scope](#product-scope)
- [Current capabilities](#current-capabilities)
- [Technology stack](#technology-stack)
- [Repository structure](#repository-structure)
- [Architecture](#architecture)
- [Backend](#backend)
- [Live job ingestion](#live-job-ingestion)
- [Frontend](#frontend)
- [API reference](#api-reference)
- [Local development setup](#local-development-setup)
- [Configuration](#configuration)
- [Database](#database)
- [Testing and verification](#testing-and-verification)
- [Operational notes and limitations](#operational-notes-and-limitations)
- [Security considerations](#security-considerations)
- [Development conventions](#development-conventions)
- [Roadmap direction](#roadmap-direction)

---

## Product scope

Nuvaz is designed primarily for job candidates, rather than employers or recruiters. The intended workflow is to help a candidate:

1. Discover relevant job opportunities.
2. Review job information and employer application links.
3. Maintain a candidate profile and resume-related information.
4. Organize submitted applications and their statuses.
5. Keep useful notes and manage focused job-search sessions.

The project is being developed as a monorepo with separately run frontend and backend applications.

## Current capabilities

The codebase currently includes the following areas:

| Area | Current implementation |
|---|---|
| Job browsing | React pages and components for displaying job listings. |
| Live job feed | Spring services retrieve public job-board data, normalize it, and persist it in PostgreSQL. |
| Job search | Backend paginated search supports keyword and other job filters. |
| Application tracking | Frontend tracker and backend application endpoints/entities. |
| Candidate profile | Frontend profile form and local application state. |
| Settings and appearance | Theme and workspace-layout controls. |
| Focus timer | Frontend timer interface and completion overlay. |
| Application notes | Frontend notes interface associated with tracked applications. |
| Chat interface | Floating chat widget with local demonstration behavior; it is not evidence of a connected production AI assistant. |

Some frontend state is persisted in browser local storage. That is different from server-side account storage and should not be treated as cross-device synchronization.

### Product boundaries

The current workflow does not automatically submit applications to employers. Job cards and detail views provide application links for the candidate to review and use.

The following are product directions, not claims of completed functionality:

- AI-powered job matching.
- AI-assisted resume and cover-letter drafting.
- An AI job-search assistant connected to real model services.
- Candidate-approved application preparation and submission integrations.

The intended approval model is that the candidate reviews and explicitly approves application material and any external action.

---

## Technology stack

### Frontend

- React
- JavaScript
- Vite
- CSS
- Browser local storage for selected client-side persistence

### Backend

- Java 27
- Spring Boot 4.2.0
- Spring MVC / REST controllers
- Spring Data JPA
- Hibernate ORM
- Maven Wrapper
- Jackson JSON processing
- Spring `RestClient` for external HTTP requests

### Database

- PostgreSQL
- Hibernate/JPA entity persistence
- Database schema updates currently configured through `spring.jpa.hibernate.ddl-auto=update`

### Development and source control

- Node.js and npm for the frontend
- Maven Wrapper for backend build tasks
- Git and GitHub
- A CI workflow has previously run the backend Maven verification command.

---

## Repository structure

The repository is organized as a monorepo:

```text
nuvaz-platform/
├── .gitignore
├── frontend/
│   ├── package.json
│   ├── package-lock.json
│   ├── index.html
│   ├── vite.config.js
│   ├── eslint.config.js
│   ├── public/
│   │   ├── favicon.svg
│   │   └── icons.svg
│   └── src/
│       ├── main.jsx
│       ├── App.jsx
│       ├── App.css
│       ├── index.css
│       ├── ChatWidget.jsx
│       ├── ChatWidget.css
│       ├── components/
│       ├── pages/
│       ├── services/
│       ├── hooks/
│       └── assets/
└── backend/
    ├── pom.xml
    ├── mvnw
    ├── mvnw.cmd
    └── src/
        ├── main/
        │   ├── java/com/nuvaz/
        │   │   ├── NuvazApplication.java
        │   │   ├── HelloController.java
        │   │   ├── Job.java
        │   │   ├── JobApplication.java
        │   │   ├── RestClientConfig.java
        │   │   ├── controller/
        │   │   ├── dto/
        │   │   ├── entity/
        │   │   ├── repository/
        │   │   └── service/
        │   └── resources/
        │       └── application.properties
        └── test/
            └── java/com/nuvaz/
```

The exact set of files can evolve as the application develops. The folders have the following responsibilities:

| Location | Responsibility |
|---|---|
| `frontend/src/App.jsx` | Root React application, navigation, shared state, and page composition. |
| `frontend/src/pages/` | Page-level UI such as Browse Jobs, Dashboard, Tracker, Profile, Networking, and Settings. |
| `frontend/src/components/` | Reusable UI components such as job sections and shared icons. |
| `frontend/src/services/` | Frontend modules that communicate with backend endpoints. |
| `frontend/src/hooks/` | Reusable React hooks, including local-storage state handling. |
| `frontend/src/App.css` | Main application layout and component styling. |
| `frontend/src/index.css` | Global styles and shared theme variables. |
| `backend/.../controller/` | HTTP endpoint definitions and request handling. |
| `backend/.../dto/` | Data-transfer objects used at API boundaries. |
| `backend/.../entity/` | JPA entities mapped to database tables. |
| `backend/.../repository/` | Spring Data database access interfaces and custom queries. |
| `backend/.../service/` | Business logic and external job-board integrations. |
| `backend/.../RestClientConfig.java` | Shared HTTP client and scheduling configuration. |
| `backend/src/main/resources/application.properties` | Runtime and database configuration. |

---

## Architecture

At a high level, the application follows this request flow:

```text
Candidate
   |
   v
React frontend (Vite)
   |
   | HTTP / JSON
   v
Spring Boot REST API
   |
   +--> Controllers
   |       |
   |       v
   +--> Services
   |       |
   |       +--> External public job-board endpoints
   |       |
   |       v
   +--> Spring Data JPA repositories
              |
              v
         PostgreSQL
```

### Responsibilities by layer

1. **Frontend:** renders the interface, collects user input, manages page-level state, and calls backend services.
2. **Controller:** defines HTTP routes, reads request parameters or bodies, and delegates work to a service.
3. **Service:** performs application logic, coordinates integrations, and calls repositories.
4. **Repository:** performs database operations through Spring Data JPA.
5. **Entity:** represents persisted database records.
6. **DTO:** represents data exchanged between application layers or exposed through an API.

Keeping these responsibilities separate makes the code easier to test, maintain, and extend.

---

## Backend

### Application entry point

`NuvazApplication.java` is the Spring Boot application entry point. It starts the application context and enables component discovery and framework auto-configuration.

### Controllers

The current API includes controllers for:

- Basic application connectivity (`HelloController`).
- Stored job operations (`JobController`).
- Application creation (`JobApplicationController`).
- Live job search (`LiveJobController`).

Controllers should remain focused on HTTP concerns. Validation, orchestration, and business rules belong in service-layer code.

### Services

The backend includes services for:

- Stored job operations (`JobService`).
- Application creation (`JobApplicationService`).
- Live job ingestion and search (`LiveJobService`).
- External job-board retrieval and normalization.

### Entities and DTOs

The codebase contains two main persistence concepts:

- `Job` represents a manually stored job record.
- `JobApplication` represents an application record.
- `StoredLiveJob` represents a normalized job retrieved from an external job board and stored locally.

`LiveJob` is a transfer object used to carry normalized external job data before or during persistence and API responses.

The live-job record uses an internal database identifier and an external source identifier. The source plus external identifier is constrained to prevent duplicate records from the same source.

### Repositories

Spring Data repositories provide standard persistence operations:

- `JobRepository`
- `JobApplicationRepository`
- `StoredLiveJobRepository`

`StoredLiveJobRepository` also supports paginated filtering for live jobs.

---

## Live job ingestion

The live job subsystem retrieves public job-board listings, maps provider-specific responses into the shared `LiveJob` model, and stores the normalized results.

### Provider adapters

The service layer contains adapters for the following job-board platforms:

- Ashby
- Breezy
- Greenhouse
- Lever
- Personio
- Recruitee
- Rippling
- SmartRecruiters
- Teamtailor
- Workable

These adapters do not all expose identical fields. A provider may omit salary, workplace type, publication date, or description data. The normalized model therefore may contain null or fallback values for some fields.

Provider availability, endpoint behavior, response formats, and rate limits can change. Each integration should be monitored and tested independently.

### Normalized job fields

The `LiveJob` data model includes:

| Field | Meaning |
|---|---|
| `externalId` | Identifier assigned by the external job source. |
| `source` | Provider name, such as Greenhouse or Ashby. |
| `title` | Job title. |
| `company` | Employer name. |
| `location` | Job location text. |
| `workplaceType` | Workplace arrangement when supplied by the source. |
| `salary` | Salary information when available. |
| `description` | Job description or description content. |
| `jobUrl` | URL for the job listing. |
| `applyUrl` | URL for the application flow, when supplied. |
| `postedAt` | Publication date/time value when supplied. |

### Refresh behavior

The live-job service is configured to:

- Trigger an initial refresh after application startup.
- Schedule subsequent refreshes every 30 minutes.
- Avoid overlapping refresh operations using an in-process refresh guard.
- Retrieve provider data asynchronously.
- Save normalized records to PostgreSQL.
- Serve stored data through a paginated API.

The refresh interval and provider board configuration are controlled by backend properties.

### Configured example boards

The current configuration includes these example board mappings:

```properties
nuvaz.jobs.greenhouse-boards=Airbnb=airbnb,Discord=discord,GitLab=gitlab,Figma=figma
nuvaz.jobs.ashby-boards=OpenAI=openai,Linear=linear,Notion=notion,Ramp=ramp
nuvaz.jobs.lever-boards=Spotify=spotify,Zoox=zoox
```

A board mapping associates a company display name with the provider-specific board identifier. Add or change mappings only after confirming that the board identifier is valid for that provider.

---

## Frontend

The frontend is a React single-page application served locally by Vite during development.

### Application entry

- `main.jsx` mounts the React application into the HTML root element.
- `App.jsx` coordinates the main application shell, navigation, shared state, and page rendering.
- `index.html` provides the browser document and root mount element.

### Main application areas

The current UI includes page-level experiences for:

- Dashboard
- Browse Jobs
- Application Tracker
- Networking
- Profile
- Settings

The exact page composition and available interactions are defined by the current React source.

### Shared UI

Reusable interface code includes:

- Shared icon rendering.
- Job cards and job-list sections.
- Chat widget.
- Reusable local-storage hook.

### Styling and themes

- `index.css` defines global browser/page styles and shared theme variables.
- `App.css` defines the main shell, navigation, page layouts, job cards, tracker, overlays, and responsive rules.
- `ChatWidget.css` defines the floating chat interface.

The design uses a monochrome visual system and CSS custom properties for much of its theme behavior. The stylesheet cascade is order-dependent: later selectors may intentionally refine earlier component rules.

### Browser persistence

The frontend includes a `useLocalStorage` hook for persisting selected state in the browser.

Browser local storage:
- Is specific to the browser profile and origin.
- Is not a substitute for server-side user accounts or database persistence.
- Does not automatically synchronize data between devices.
- Should not be used to store secrets or sensitive credentials.

The chat widget currently behaves as a local interface demonstration; a production AI service integration should be documented separately when it exists.

---

## API reference

The backend runs on `http://localhost:8080` by default.

| Method | Endpoint | Purpose |
|---|---|---|
| `GET` | `/api/hello` | Basic connectivity check. |
| `GET` | `/api/jobs` | Retrieve stored jobs. |
| `POST` | `/api/jobs` | Create a stored job. |
| `GET` | `/api/jobs/{id}` | Retrieve a stored job by ID. |
| `POST` | `/api/applications` | Create an application record. |
| `GET` | `/api/jobs/live` | Retrieve paginated live jobs with supported filters. |

### Live jobs query parameters

`GET /api/jobs/live` supports the following query parameters:

| Parameter | Purpose |
|---|---|
| `page` | Zero-based page index. |
| `size` | Number of records requested per page; the controller applies bounds. |
| `keyword` | Search text. |
| `company` | Company filter. |
| `location` | Location filter. |
| `workplaceType` | Workplace arrangement filter. |
| `source` | Job-board source filter. |
| `sortBy` | Sort field selected from the controller's allowed values. |

Example:

```http
GET http://localhost:8080/api/jobs/live?page=0&size=20
```

Filtered example:

```http
GET http://localhost:8080/api/jobs/live?page=0&size=20&keyword=engineer&location=Remote&source=Greenhouse
```

The controller and repository are the source of truth for accepted filter values, sorting behavior, and pagination limits.

### Example application request

The application endpoint accepts a JSON request body. The exact required fields should be confirmed from the current `JobApplicationController` and `JobApplication` classes before using this example in an API client:

```http
POST http://localhost:8080/api/applications
Content-Type: application/json
```

```json
{
  "applicantName": "Candidate Name",
  "email": "candidate@example.com",
  "resumeLink": "https://example.com/resume",
  "jobId": 1
}
```

This example illustrates the currently documented entity fields; it is not a substitute for request validation or a dedicated API schema.

---

## Local development setup

These instructions assume Windows 11 and PowerShell.

### Prerequisites

Install and configure:

1. **Git** — to clone and manage the repository.
2. **Node.js and npm** — required by the React/Vite frontend.
3. **Java 27 JDK** — required by the current backend build.
4. **PostgreSQL** — required by the backend persistence configuration.

The backend includes the Maven Wrapper, so a separate Maven installation is not required for normal project commands.

### 1. Clone the repository

```powershell
git clone https://github.com/nehallopes/nuvaz.git
cd nuvaz
```

If the repository is already on your machine, open the existing project directory instead.

### 2. Create the PostgreSQL database

Using pgAdmin or `psql`, create a database named:

```sql
CREATE DATABASE nuvaz_db;
```

The current default database username is `postgres`. The application password is supplied through an environment variable and should not be committed to source control.

### 3. Configure and run the backend

Open a PowerShell terminal:

```powershell
cd .\backend
```

Set the database password for this terminal session:

```powershell
$env:DB_PASSWORD = Read-Host "Enter PostgreSQL password"
```

If your PostgreSQL username is not `postgres`, set it as well:

```powershell
$env:DB_USERNAME = Read-Host "Enter PostgreSQL username"
```

Start Spring Boot:

```powershell
.\mvnw.cmd spring-boot:run
```

The backend should be available at:

```text
http://localhost:8080
```

Keep this terminal open while using the application. The environment variables apply to the current PowerShell session.

### 4. Install and run the frontend

Open a second PowerShell terminal:

```powershell
cd C:\Users\<your-user>\Documents\nuvaz-platform\frontend
```

Install dependencies:

```powershell
npm install
```

Start the Vite development server:

```powershell
npm run dev
```

The frontend is normally available at:

```text
http://localhost:5173
```

Keep both the frontend and backend terminals running during local development.

### 5. Verify connectivity

Open the following URL in a browser or API client:

```text
http://localhost:8080/api/hello
```

Then open:

```text
http://localhost:5173
```

If the frontend loads but job data is unavailable, check that the backend is running and can connect to PostgreSQL.

---

## Configuration

The backend configuration is in:

```text
backend/src/main/resources/application.properties
```

The current database settings are:

```properties
spring.application.name=nuvaz
spring.datasource.url=jdbc:postgresql://localhost:5432/nuvaz_db
spring.datasource.username=${DB_USERNAME:postgres}
spring.datasource.password=${DB_PASSWORD}
spring.datasource.driver-class-name=org.postgresql.Driver
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
```

### Configuration reference

| Property | Purpose |
|---|---|
| `spring.application.name` | Spring application name. |
| `spring.datasource.url` | PostgreSQL JDBC connection URL. |
| `spring.datasource.username` | Database username; defaults to `postgres` if `DB_USERNAME` is not set. |
| `spring.datasource.password` | Reads the password from `DB_PASSWORD`. |
| `spring.datasource.driver-class-name` | PostgreSQL JDBC driver. |
| `spring.jpa.hibernate.ddl-auto` | Allows Hibernate to update the schema based on mapped entities. |
| `spring.jpa.show-sql` | Writes generated SQL statements to application logs. |

The REST client configuration sets connection and read timeouts for outbound HTTP requests. The application also enables scheduled tasks for the live-job refresh process.

Do not place real credentials in `application.properties`, source files, screenshots, issue trackers, or Git commits.

---

## Database

The backend uses PostgreSQL database `nuvaz_db`.

The current persistence model includes:

| Entity | Purpose |
|---|---|
| `Job` | Stored job records. |
| `JobApplication` | Candidate application records. |
| `StoredLiveJob` | Normalized external job listings retained in the database. |

### Schema management

Hibernate is currently configured with:

```properties
spring.jpa.hibernate.ddl-auto=update
```

This is convenient during development because Hibernate can update tables based on entity mappings. For a production environment, schema changes should be managed through reviewed database migrations rather than relying on automatic schema updates.

### Live-job uniqueness

Live job records use the provider source and external job identifier as a uniqueness boundary. This allows the ingestion process to recognize an already stored listing from the same provider.

---

## Testing and verification

### Backend

Run the Maven verification lifecycle from the backend directory:

```powershell
.\mvnw.cmd verify
```

This runs the configured Maven verification phases, including available tests.

The repository contains a Spring Boot test source under:

```text
backend/src/test/java/com/nuvaz/nuvaz/
```

A successful build verifies the configured build and test tasks; it does not by itself prove that every external job provider is reachable or that every UI workflow is covered by automated tests.

### Frontend

The frontend uses Vite and ESLint configuration. Available npm scripts are defined in:

```text
frontend/package.json
```

Useful commands commonly include:

```powershell
npm run dev
npm run build
npm run lint
```

Run only scripts that are present in the current `package.json`.

### Manual API checks

Use Postman or another HTTP client to verify:

- `/api/hello`
- Stored job retrieval and creation.
- Application creation.
- Live-job pagination and filters.

When testing creation endpoints, use development data and avoid real personal information.

---

## Operational notes and limitations

1. **External providers can change their APIs.** Public job-board endpoints may change response structures, availability, and rate limits.
2. **Provider data is not uniform.** Salary, workplace type, dates, and descriptions may be missing or represented differently.
3. **Refresh is not instantaneous.** Live listings are retrieved on startup and on the configured scheduled interval; the UI reads the stored feed.
4. **Refresh is application-instance local.** The in-process guard prevents overlapping refresh work within one running application instance; it is not a distributed lock across multiple backend instances.
5. **A failed provider should not be assumed healthy.** Check logs and test providers independently.
6. **Local storage is browser-specific.** Client-side persistence is not account-level persistence.
7. **The chat widget is not yet a production AI integration.** Do not represent its local demo responses as connected AI functionality.
8. **The application flow is candidate-controlled.** External application pages are opened for the candidate; the current product does not bypass employer controls or automatically submit applications.
9. **Workday is not listed as a configured provider adapter.** Workday integrations are tenant-specific and should not be described as supported unless a verified implementation is added.
10. **Deployment is separate from local development.** Cloud hosting and continuous deployment are not part of the setup steps in this README.

---

## Security considerations

Before exposing Nuvaz to real users or deploying it publicly, review the following:

- Add authentication and authorization for user-specific data.
- Ensure candidates can access only their own profiles and applications.
- Validate and constrain all incoming request data.
- Use DTOs and explicit validation at API boundaries.
- Avoid exposing internal exception details or database information.
- Keep credentials in environment variables or a dedicated secrets manager.
- Use HTTPS in deployed environments.
- Configure CORS for explicitly approved frontend origins.
- Apply rate limits and appropriate abuse protection to public endpoints.
- Review external URLs before opening or using them.
- Establish retention and deletion policies for candidate data and resumes.
- Avoid storing sensitive resume files as unrestricted public links.
- Replace development-oriented schema auto-update with controlled migrations before production.
- Review logging so that passwords, tokens, and sensitive candidate information are not recorded.

This section is a development checklist, not a claim that all controls are already implemented.

---

## Development conventions

To keep the codebase maintainable as the team grows:

- Keep controllers focused on HTTP request and response handling.
- Put business logic in services.
- Keep persistence access in repositories.
- Use DTOs for API contracts instead of exposing persistence entities unnecessarily.
- Keep provider-specific parsing inside the corresponding provider service.
- Normalize external job data into the shared live-job model.
- Handle missing provider fields without assuming every source returns the same data.
- Keep frontend API calls in service modules rather than duplicating request logic across pages.
- Prefer reusable components for shared UI behavior.
- Keep theme values centralized in CSS custom properties.
- Preserve the cascade intentionally when editing the stylesheets.
- Add or update tests when changing API contracts, persistence behavior, or provider mappings.
- Document configuration changes and required environment variables.

---

## Roadmap direction

The longer-term product direction is to make Nuvaz a candidate-centric AI job-search assistant. The intended workflow is:

```text
Discover a job
      |
      v
Review job details
      |
      v
Prepare application material
      |
      v
Candidate reviews and edits
      |
      v
Candidate explicitly approves
      |
      v
Continue through an authorized application flow
      |
      v
Track the application
```

Potential future areas include:

- Candidate profile and resume management.
- Job-to-candidate matching.
- AI-assisted resume tailoring.
- AI-assisted cover-letter drafting.
- A connected AI job-search assistant.
- Candidate-approved integrations with external application systems.
- Better application reminders and interview notes.

These items should be treated as planned work until their implementation, tests, and integration behavior are present in the repository.

---

## License

No license terms are specified here. Add a `LICENSE` file before distributing the project as open-source software.
