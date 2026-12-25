# Permit Tracker

[![CI](https://github.com/gaganjitV/permit-tracker-api/actions/workflows/ci.yml/badge.svg)](https://github.com/gaganjitV/permit-tracker-api/actions/workflows/ci.yml)
![Java 21](https://img.shields.io/badge/Java-21-1c46c4)
![Spring Boot 4](https://img.shields.io/badge/Spring_Boot-4-1c46c4)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17-1c46c4)

A full-stack app for a permit office. People apply for permits and licenses, clerks review
them, and every status change is recorded.

Each application is a building on a 3D blueprint. A draft is only an outline, and approving
it finishes the building.

**[Try the live demo](https://permit-tracker-34s1.onrender.com)** with one of the [demo logins](#demo-logins).
It sleeps when nobody is using it, so the first load can take a minute or two.

![A clerk opens an application, starts the review and approves it. Its building goes up.](docs/demo.gif)

## What it does

- **Applicants** start a draft, submit it, withdraw it, or delete it before it is submitted.
- **Clerks** see the longest wait first, review applications, leave notes, and approve or deny.
- **Staff** also get reports: counts by status and type, decisions by clerk, and average time to a decision.
- **Every change is logged** with who made it and when.

| Sign in | See every request the page sends |
| --- | --- |
| ![Sign-in page with a 3D blueprint city](docs/sign-in.png) | ![Request log showing a 409 Conflict and its JSON](docs/requests.png) |

## Built with

| Part | Tools |
| --- | --- |
| Back end | Java 21, Spring Boot 4, Spring Security, Spring Data JPA |
| Database | PostgreSQL, Flyway migrations, SQL functions for the reports |
| Front end | JavaScript, CSS, three.js |
| Tests | JUnit 5, Mockito, MockMvc, Testcontainers |
| Delivery | Docker, GitHub Actions |

## Run it

You need JDK 21. IntelliJ IDEA includes Maven.

**The quick way, no database:** run `PermitTrackerApplication`, then open
<http://localhost:8080>. It starts with a few made-up applications, and anything you add is
lost when you stop it.

**With PostgreSQL** (needs Docker): start the database, then run `PermitTrackerApplication`
with the active profile set to `postgres`.

```
docker compose up -d db
```

**Everything in Docker:**

```
docker compose --profile full up --build
```

### Demo logins

| Login | Role |
| --- | --- |
| `clerk@example.com` | Staff |
| `ana@example.com` | Applicant |
| `ben@example.com` | Applicant |

The password is `demo` unless you set `DEMO_PASSWORD`. The accounts are made up.

## How it works

```mermaid
flowchart LR
    Page["Web page<br>app.js, api.js"] -->|JSON over HTTP| Controller
    Controller --> Service
    Service --> Rules["Domain rules"]
    Service --> Repo["ApplicationRepository<br>(interface)"]
    Repo --> Memory["In memory"]
    Repo --> Postgres[("PostgreSQL")]
```

- **The status rules are in one place,** the `ApplicationStatus` enum. The page asks the API which
  moves are allowed, so the rules are never written twice.
- **The service only knows the interface,** so the storage can change without touching it.
- **Two clerks can't overwrite each other.** With PostgreSQL, the second one gets a `409 Conflict`.
- **Someone else's application looks missing.** You get a `404`, so nobody can learn which ids exist.

### Status rules

```mermaid
stateDiagram-v2
    [*] --> DRAFT
    DRAFT --> SUBMITTED
    SUBMITTED --> IN_REVIEW
    IN_REVIEW --> NEEDS_INFO
    NEEDS_INFO --> IN_REVIEW
    IN_REVIEW --> APPROVED
    IN_REVIEW --> DENIED
    APPROVED --> [*]
    DENIED --> [*]
```

An applicant can also withdraw at any point before a decision. Applicants submit and withdraw
their own applications, and staff make every other move. A move that breaks the rules gets a
`409 Conflict`.

## API

Try every endpoint in the [live API docs](https://permit-tracker-34s1.onrender.com/swagger-ui.html), or at
<http://localhost:8080/swagger-ui.html> with the app running on your computer.

| Request | Who | What it does |
| --- | --- | --- |
| `GET /me` | Anyone logged in | Show who is logged in |
| `POST /applications` | Anyone logged in | Start a draft |
| `GET /applications/mine` | Anyone logged in | List your own applications |
| `GET /applications/{id}` | Owner or staff | Show one application |
| `DELETE /applications/{id}` | Owner | Delete it while it is still a draft |
| `GET /applications/{id}/history` | Owner or staff | Show every status change |
| `GET /applications/{id}/moves` | Owner or staff | List the moves you can make now |
| `PATCH /applications/{id}/status` | Owner or staff | Move it to a new status |
| `GET /applications/{id}/notes` | Owner or staff | Show the notes from staff |
| `POST /applications/{id}/notes` | Staff | Add a note |
| `GET /applications?status=SUBMITTED` | Staff | List applications |
| `GET /applications/waiting` | Staff | Open applications, longest wait first |
| `GET /reports/by-status` | Staff | Count applications in each status |
| `GET /reports/by-type` | Staff | Count applications of each type |
| `GET /reports/by-clerk` | Staff | Decisions and average time for each clerk |
| `GET /reports/processing-time` | Staff | Average time to a decision |

## Where things are

| Folder | What is in it |
| --- | --- |
| `api` | Controllers, and the JSON that goes in and out |
| `service` | The steps behind each request, and who may do what |
| `domain` | The rules, in plain Java with no Spring |
| `memory`, `database` | The two kinds of storage |
| `config` | Security, profiles and the demo data |
| `resources/static` | The web page. Spring serves it, so there is no build step |
| `resources/db/migration` | The database tables and SQL functions, in order |

## Tests

```
mvn test
```

The same API tests run twice: once with the in-memory storage and once against a real
PostgreSQL in Docker. The PostgreSQL ones are skipped if Docker is not running. GitHub Actions
runs the tests on every push.
