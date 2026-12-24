# Tasklane

[![CI](https://github.com/MironescuOctavian/tasklane/actions/workflows/ci.yml/badge.svg)](https://github.com/MironescuOctavian/tasklane/actions/workflows/ci.yml)

> 🚧 **Work in progress.** The backend works and is tested. The front end is a first version, and there
> is no public demo yet; see the [roadmap](#roadmap) for what comes next.

**Real-time team Kanban boards.** Teams share workspaces, members get roles, and
everyone looking at a board sees cards appear and move live, without refreshing.

The backend is built with **Java 25, Spring Boot 4, PostgreSQL, Flyway, Spring Security (JWT) and WebSockets (STOMP)**,
tested against a real database with **Testcontainers**, packaged with **Docker**, and checked by
**GitHub Actions** on every push. The front end is **React + TypeScript**.

## Features

- **Accounts and JWT auth**: register, log in, stateless bearer tokens (BCrypt password hashes)
- **Workspaces with roles**: `OWNER` > `ADMIN` > `MEMBER` > `VIEWER`, enforced on every request
- **Boards, columns and cards**: create, edit, assign, move between columns, reorder, delete
- **Live updates**: STOMP over WebSocket; members subscribe to a board and receive every change
- **Conflict detection**: optimistic locking stops two people overwriting each other's edits (HTTP 409)
- **Audit log**: every change is stored as an activity event (`jsonb` payload) and can be listed per board
- **API docs**: OpenAPI with Swagger UI at `/swagger-ui.html`
- **Errors as [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457) problem details**, with validation on every request body

## Architecture

```mermaid
flowchart LR
    Client["Web client<br/>(React)"]
    subgraph API["Spring Boot API"]
        REST["REST controllers"]
        SVC["Services<br/>+ AccessGuard"]
        ACT["ActivityService"]
        WS["STOMP broker<br/>/topic/boards/{id}"]
    end
    DB[("PostgreSQL<br/>Flyway migrations")]

    Client -- "HTTPS + JWT" --> REST
    Client <-- "WebSocket + JWT" --> WS
    REST --> SVC --> DB
    SVC --> ACT --> DB
    ACT -. "after commit" .-> WS
```

A change follows one path: **REST call → service checks the caller's role → writes to PostgreSQL and
the activity log in one transaction → after commit, the event is pushed to every subscriber of that board.**

Packages are organised by feature (`auth`, `workspace`, `board`, `card`, `activity`, `realtime`),
not by layer.

## Design decisions

| Problem | Decision |
|---|---|
| Two people edit the same card at once | `@Version` optimistic locking. Clients send the version they saw; a stale write gets **409** instead of silently overwriting. |
| Reordering cards without rewriting the whole column | **Gap ranking**: positions are spaced 65,536 apart and a moved card takes the midpoint of its neighbours, so a move is usually a one-row update. The column is renumbered only when a gap runs out ([`Ranking`](src/main/java/com/octavianmironescu/tasklane/board/Ranking.java)). |
| Two cards dropped into the same slot at the same moment | Ordering changes take a `SELECT … FOR UPDATE` lock on the board row, so they run one after the other. |
| Clients seeing changes that later roll back | Events are broadcast with `@TransactionalEventListener`, i.e. **only after commit**. |
| Browsers can't send headers on the WebSocket handshake | The JWT goes in the STOMP `CONNECT` frame; every `SUBSCRIBE` is checked against board membership ([`StompAuthInterceptor`](src/main/java/com/octavianmironescu/tasklane/realtime/StompAuthInterceptor.java)). |
| Leaking which boards exist | Non-members get **404**, not 403. Members with too low a role get **403**. All checks go through one class, [`AccessGuard`](src/main/java/com/octavianmironescu/tasklane/workspace/AccessGuard.java). |
| Schema drift | Flyway owns the schema; Hibernate runs with `ddl-auto: validate`. |

## Run it

**Requirements:** JDK 25 (IntelliJ's bundled one works) and Docker Desktop.

```bash
# Everything in Docker: PostgreSQL + API on http://localhost:8080
docker compose up --build

# Or: database in Docker, app from IntelliJ / the command line
docker compose up db
./gradlew bootRun
```

To use the web app, keep the backend running and start the front end (needs Node.js 24+):

```bash
cd frontend
npm install
npm run dev
```

Then open **http://localhost:5173** and create an account. Open the same board in two windows to see
the live updates.

To explore the API instead, open **http://localhost:8080/swagger-ui.html**, or open [`http/tasklane.http`](http/tasklane.http)
in IntelliJ and run the requests top to bottom (register → workspace → board → card → move).

| Environment variable | Default | Purpose |
|---|---|---|
| `DATABASE_URL` | `jdbc:postgresql://localhost:5432/tasklane` | JDBC URL |
| `DATABASE_USERNAME` / `DATABASE_PASSWORD` | `tasklane` / `tasklane` | DB credentials |
| `JWT_SECRET` | a development-only value | HMAC key for tokens, **32+ characters; always set it outside development** |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173,http://localhost:3000` | Front-end origins allowed to call the API |

## Tests

```bash
./gradlew test
```

- **Unit tests**: ranking maths, JWT issuing and validation
- **Integration tests** (Testcontainers + real PostgreSQL): the full flow with three users and three
  roles, 404 vs 403, stale-version conflicts, 20 consecutive reorders that force a renumber, auth error codes,
  live WebSocket delivery, and outsiders being refused a subscription

Integration tests are skipped when Docker isn't running and always run in CI.

The front end's card-moving logic has its own unit tests: `cd frontend && npm test`.

## Front end

In [`frontend/`](frontend): React, TypeScript, Vite, TanStack Query, dnd-kit, STOMP.js and Tailwind CSS.

- Moved cards appear in their new place **immediately**, and go back if the server rejects the move
- When the WebSocket reports a change, the board is reloaded from the REST API, so there is one source of truth
- After a lost connection it reconnects and reloads, so missed changes still show up
- Cards can be dragged with a mouse, by touch or with the keyboard

## API overview

| Method | Path | Role needed |
|---|---|---|
| `POST` | `/api/auth/register`, `/api/auth/login` | none |
| `GET` | `/api/me` | signed in |
| `POST` / `GET` | `/api/workspaces` | signed in |
| `GET` | `/api/workspaces/{id}` | VIEWER |
| `GET` / `POST` | `/api/workspaces/{id}/members` | VIEWER / ADMIN |
| `GET` / `POST` | `/api/workspaces/{id}/boards` | VIEWER / ADMIN |
| `GET` | `/api/boards/{id}` (columns + cards) | VIEWER |
| `POST` | `/api/boards/{id}/columns` | ADMIN |
| `POST` | `/api/boards/{id}/cards` | MEMBER |
| `PUT` | `/api/cards/{id}` | MEMBER |
| `POST` | `/api/cards/{id}/move` | MEMBER |
| `DELETE` | `/api/cards/{id}` | MEMBER |
| `GET` | `/api/boards/{id}/activity?limit=50` | VIEWER |
| WS | `/ws` → subscribe `/topic/boards/{id}` | VIEWER |

## Roadmap

- [x] React front end: log in, boards, drag and drop, live updates
- [ ] Front end: edit, assign and delete cards, add columns, manage members, activity feed
- [ ] Card comments with `@mentions` and notifications
- [ ] File attachments stored in S3-compatible storage (Cloudflare R2), using pre-signed URLs
- [ ] Email invitations for people without an account
- [ ] Refresh tokens and rate limiting on auth endpoints
- [ ] Rename and delete for boards and columns, and archived cards
- [ ] Multi-instance WebSockets via Redis pub/sub or a RabbitMQ STOMP relay
- [ ] Deploy (e.g. Fly.io or Railway + managed PostgreSQL) with a public demo account

## License

[MIT](LICENSE)
