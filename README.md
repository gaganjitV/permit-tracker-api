# Permit & License Application Tracker

A web page and API for a permit office. Applicants submit permit or license applications, staff
review and approve or deny them, and every status change is logged.

Built with Java 21, Spring Boot 4, Spring Data JPA, Spring Security, PostgreSQL and Flyway.
The web page is plain JavaScript and CSS, with three.js for the 3D view.

## Run it

You need JDK 21. IntelliJ IDEA includes Maven.

**Without a database:** run `PermitTrackerApplication`, then open
<http://localhost:8080>. It starts with a few made-up applications, and anything you add is
lost when you stop it. The API docs are at <http://localhost:8080/swagger-ui.html>.

**With PostgreSQL** (needs Docker):

```
docker compose up -d db
```

Then run `PermitTrackerApplication` with the active profile set to `postgres`.

**Everything in Docker:** `docker compose --profile full up --build`

### Demo logins

| Login | Role |
| --- | --- |
| ana@example.com | Applicant |
| ben@example.com | Applicant |
| clerk@example.com | Staff |

The password is `demo` unless you set `DEMO_PASSWORD`. These accounts are for local use only.

## The web page

Every application is a building on a 3D blueprint. A draft is only an outline, and it gets
built as the application moves toward approval.

- Staff land on the applications waiting for review, longest wait first.
- Applicants can start, submit and withdraw their own.
- The bar at the bottom shows every request the page sends. Open it to send your own.

The files are in `src/main/resources/static`, and Spring serves them. There is no build step.

| File | What it does |
| --- | --- |
| `js/api.js` | Sends every request to the API |
| `js/app.js` | Login, lists, details and reports |
| `js/city.js` | The 3D blueprint |
| `js/console.js` | The request bar at the bottom |

## Endpoints

| Request | Who | What it does |
| --- | --- | --- |
| `POST /applications` | Anyone logged in | Start a draft |
| `GET /applications/{id}` | Owner or staff | Show one application |
| `GET /applications/{id}/history` | Owner or staff | Show every status change |
| `GET /applications/{id}/notes` | Owner or staff | Show the notes from staff |
| `GET /applications/{id}/moves` | Owner or staff | List the moves you can make now |
| `PATCH /applications/{id}/status` | Owner or staff | Move it to a new status |
| `GET /me` | Anyone logged in | Show who is logged in |
| `GET /applications/mine` | Anyone logged in | List your own applications |
| `POST /applications/{id}/notes` | Staff | Add a note |
| `GET /applications?status=SUBMITTED` | Staff | List applications |
| `GET /applications/waiting` | Staff | Open applications, longest wait first |
| `GET /reports/by-status` | Staff | Count applications in each status |
| `GET /reports/by-type` | Staff | Count applications of each type |
| `GET /reports/by-clerk` | Staff | Decisions and average time for each clerk |
| `GET /reports/processing-time` | Staff | Average time to a decision |

## Status rules

| From | Can move to |
| --- | --- |
| DRAFT | SUBMITTED, WITHDRAWN |
| SUBMITTED | IN_REVIEW, WITHDRAWN |
| IN_REVIEW | NEEDS_INFO, APPROVED, DENIED, WITHDRAWN |
| NEEDS_INFO | IN_REVIEW, WITHDRAWN |
| APPROVED, DENIED, WITHDRAWN | nothing, these are final |

Applicants can submit and withdraw their own applications. Staff make every other move.
A move that breaks the rules gets a `409 Conflict`.

## How it fits together

```
request -> api -> service -> domain rules
                     |
                     v
        ApplicationRepository (interface)
             /                 \
   in-memory version     PostgreSQL version
```

The service only knows the interface, so the storage can change without touching it.

## Tests

```
mvn test
```

The same API tests run twice: once with the in-memory storage and once against a real
PostgreSQL in Docker. The PostgreSQL ones are skipped if Docker is not running.
