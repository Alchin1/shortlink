# Shortlink

**A full-stack URL shortener with accounts, custom aliases, QR codes and privacy-friendly click analytics.**

Shortlink turns long URLs into short, shareable links, then shows you how they perform: clicks and unique visitors per day, top referrers, devices, browsers and operating systems. It is built with **Java 21 / Spring Boot 4**, **PostgreSQL** and a **React + TypeScript** frontend, and ships with unit, integration and end-to-end tests, Docker images and CI.

[![CI](https://github.com/Alchin1/shortlink/actions/workflows/ci.yml/badge.svg)](https://github.com/Alchin1/shortlink/actions/workflows/ci.yml)

**Live demo:** **<https://shortlink-vxg8.onrender.com>** (free tier: the first request after a period of inactivity can take up to a minute while the service wakes up)

<p align="center">
  <img src="docs/screenshots/landing-light.png" alt="Shortlink landing page with a freshly shortened link and its QR code" width="900">
</p>

| Dashboard | Link analytics (dark mode) |
| --- | --- |
| ![Dashboard with totals, a clicks chart, top links and referrers](docs/screenshots/dashboard-light.png) | ![Analytics page for one link in dark mode](docs/screenshots/analytics-dark.png) |

<sub>Screenshots are from a local instance. Every number in them comes from real redirect requests sent by `frontend/scripts/screenshots.mjs`.</sub>

---

## Features

**Shortening and redirects**
- Shorten any `http`/`https` URL, with or without an account
- Random 7-character base62 codes (≈3.5 trillion combinations) or **custom aliases** (`/spring-sale`)
- Fast `302` redirects served from an in-memory cache; clicks are recorded asynchronously so visitors never wait
- Friendly "link unavailable" page (`404` / `410`) for unknown, expired and paused links

**Link management** (signed-in users)
- Personal dashboard with **search**, **status filters** (active / expired / paused), **sorting** and pagination
- **Edit** destination, alias, title and expiration after sharing; changes apply on the next click
- **Pause/resume** links, set **expiration dates**, **delete** links with their history
- One-click **copy to clipboard**
- **Password-protected links**: visitors enter a password on an unlock page before being redirected (stored as a BCrypt hash)

**QR codes**
- Generated server-side for every link; preview in the app and download as **PNG** (512–2048 px) or **SVG** (vector)
- **Customizable**: color presets or any code/background colors, quiet-zone margin and error-correction level, with contrast checks so codes stay scannable

**Analytics**
- Daily **clicks** and **unique visitors** (bar + line chart with a table view), selectable 7 / 30 / 90-day ranges in your time zone
- Top **referrers**, **devices**, **browsers** and **operating systems**; account-wide overview and top links
- **CSV export** per link: daily summary or one row per click, protected against spreadsheet formula injection
- **Privacy-friendly:** no IP addresses or visitor cookies are stored; unique visitors use a keyed hash that rotates daily; bots and link-preview crawlers are excluded

**Security and abuse prevention**
- Accounts with **BCrypt** password hashing and signed **JWT sessions in HttpOnly, SameSite cookies**, plus **CSRF protection**; **bearer tokens** for API clients
- **Email verification** and **password reset** by email (single-use, hashed, expiring tokens; no account enumeration), via any SMTP provider
- **Password changes and resets sign out every other session** and revoke API tokens (versioned sessions)
- **Per-account sign-in throttling** on top of per-IP rate limits, against distributed password guessing
- **URL safety checks:** rejects non-HTTP schemes (`javascript:`, `data:`), credentials in URLs, localhost/private/link-local addresses, links back to Shortlink (redirect loops), other URL shorteners (chained obfuscation), a configurable domain blocklist, and optionally URLs flagged by **Google Safe Browsing**
- **Rate limiting** (token buckets) for sign-in, link creation, redirects and the API, with `429` + `Retry-After`
- Strict **Content-Security-Policy**, `Permissions-Policy`, `Cross-Origin-Opener-Policy`, `X-Frame-Options: DENY`, `nosniff`, HSTS and referrer policy; per-user data isolation
- **CodeQL** code scanning, **Dependabot** updates and an `npm audit` gate in CI

**Experience**
- Responsive design for desktop, tablet and mobile; **light/dark/system** themes
- **Accessible**: automated WCAG 2.2 AA checks (axe-core) on every page in light and dark mode, skip link, focus management and screen-reader announcements on navigation, native dialogs, labelled controls, a table alternative for charts and reduced-motion support
- **SEO and sharing**: server-rendered titles, descriptions, canonical URLs, Open Graph/Twitter cards with a preview image, structured data, `robots.txt`, `sitemap.xml` and a web app manifest
- Landing, sign-in, registration, dashboard, analytics, settings (with account deletion), About, Privacy Policy and Terms pages
- Interactive **OpenAPI / Swagger** documentation at `/api/docs`

## Architecture

```mermaid
flowchart LR
    B[Browser / API client] -->|HTTPS| S[Spring Boot app]
    subgraph S [Spring Boot app: single container]
        direction TB
        SPA[React SPA<br/>static assets]
        SEC[Security filters<br/>JWT cookie · CSRF · rate limits]
        API[REST controllers<br/>auth · links · analytics · QR]
        R[Redirect controller]
        C[(Caffeine<br/>link cache)]
        Q[[Async click<br/>recorder]]
        SEC --> API & R
        R --> C
        R -.->|non-blocking| Q
    end
    API --> DB[(PostgreSQL<br/>Flyway schema)]
    C --> DB
    Q --> DB
```

- **One deployable.** Vite builds the React app into `frontend/dist`, which Maven packages as static content inside the Spring Boot jar. The API, the redirects and the UI share one origin, so cookies stay first-party and no CORS is needed.
- **Redirect hot path.** `GET /{code}` → Caffeine cache (evicted on edit/delete) → `302`. The click (referrer host, UA-derived browser/OS/device, daily visitor hash) is queued on a bounded executor and written with an atomic SQL counter update plus one row in `link_clicks`.
- **Schema** (Flyway `V1__init.sql`): `users`, `short_links`, `link_clicks`, with unique constraints on email and code, `CHECK` constraints on code format, URL scheme and click count, cascading deletes, and indexes for dashboard listing `(owner_id, created_at)` and analytics range scans `(link_id, clicked_at)`.

### Project structure

```
src/main/java/com/alchin/shortlink
├── auth/        registration, login, JWT cookie sessions, account deletion
├── link/        link entity & service, redirects, cache, QR codes, aliases
├── analytics/   click recording, user-agent parsing, aggregation queries
├── safety/      destination URL validation, Google Safe Browsing client
├── ratelimit/   Bucket4j token-bucket filter
├── config/      security, OpenAPI, SPA routing, async/web config
└── common/      API error model
src/main/resources/db/migration   Flyway migrations
frontend/        React + TypeScript + Vite + Tailwind CSS app, Vitest and Playwright tests
```

## Tech stack

| Layer | Technologies |
| --- | --- |
| Backend | Java 21, Spring Boot 4.2 (Web MVC, Data JPA, Security, Validation, Actuator), Hibernate 7 |
| Data | PostgreSQL 16, Flyway, HikariCP, Caffeine cache |
| Auth & security | BCrypt, Nimbus JOSE JWT (HS256), Spring Security CSRF, Bucket4j rate limiting |
| Features | ZXing (QR codes), springdoc-openapi (Swagger UI) |
| Frontend | React 19, TypeScript, Vite, Tailwind CSS 4, React Router, TanStack Query, Recharts, lucide icons |
| Testing | JUnit 5, Mockito, Testcontainers (PostgreSQL), Vitest, Testing Library, Playwright |
| Delivery | Docker (multi-stage, non-root), Docker Compose, GitHub Actions, Render blueprint |

## API

Full interactive documentation is served at **`/api/docs`** (OpenAPI JSON at `/api/openapi.json`).

| Method | Endpoint | Auth | Description |
| --- | --- | --- | --- |
| `POST` | `/api/auth/register` | none | Create an account and start a cookie session |
| `POST` | `/api/auth/login` | none | Sign in (cookie session) |
| `POST` | `/api/auth/token` | none | Exchange credentials for a bearer token |
| `POST` | `/api/auth/logout` | none | End the cookie session |
| `GET` | `/api/auth/me` | user | Current user |
| `PUT` | `/api/auth/password` | user | Change password (signs out other sessions) |
| `POST` | `/api/auth/forgot-password` | none | Email a password reset link (always `202`) |
| `POST` | `/api/auth/reset-password` | none | Set a new password with the emailed token |
| `POST` | `/api/auth/verify-email` | none | Confirm the email address with the emailed token |
| `POST` | `/api/auth/verify-email/send` | user | Re-send the verification email |
| `DELETE` | `/api/auth/me` | user | Delete account, links and analytics (password required) |
| `POST` | `/api/links` | optional | Shorten a URL (`alias` and `title` require an account) |
| `GET` | `/api/links?q=&status=&sort=&page=&size=` | user | List, search, filter and sort your links |
| `GET` | `/api/links/{id}` | user | Get one of your links |
| `PUT` | `/api/links/{id}` | user | Update destination, alias, title, expiration, enabled state |
| `DELETE` | `/api/links/{id}` | user | Delete a link and its clicks |
| `GET` | `/api/links/{id}/analytics?days=30&tz=Europe/Berlin` | user | Per-link analytics |
| `GET` | `/api/links/{id}/analytics.csv?days=30&tz=UTC&dataset=daily\|clicks` | user | Analytics as CSV |
| `GET` | `/api/stats/overview?days=30&tz=UTC` | user | Account-wide analytics |
| `GET` | `/api/qr/{code}?format=png\|svg&size=512&fg=0b1220&bg=ffffff&margin=2&ecc=M` | none | QR code image (optionally styled) |
| `POST` | `/api/unlock/{code}` | none | Check a protected link's password and get its destination |
| `GET` | `/api/config` | none | Features enabled on this server (e.g. email) |
| `GET` | `/{code}` | none | Redirect (`302`), unlock page for protected links, or `404` / `410` |
| `GET` | `/actuator/health` | none | Health check |

Errors share one JSON shape: `{"status":400,"error":"Bad Request","message":"…","timestamp":"…","errors":{"field":"…"}}`.

```bash
# Anonymous short link
curl -X POST https://<host>/api/links -H "Content-Type: application/json" \
  -d '{"url":"https://example.com/some/long/page"}'

# Authenticated, with alias and expiration
TOKEN=$(curl -s -X POST https://<host>/api/auth/token -H "Content-Type: application/json" \
  -d '{"email":"you@example.com","password":"…"}' | jq -r .accessToken)
curl -X POST https://<host>/api/links -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"url":"https://example.com","alias":"my-link","expiresAt":"2030-01-01T12:00:00Z"}'
```

> Browser sessions use the `sl_session` HttpOnly cookie; state-changing requests must echo the `XSRF-TOKEN` cookie in an `X-XSRF-TOKEN` header. Bearer-token requests don't need a CSRF token.

## Getting started

### With Docker (recommended)

```bash
git clone https://github.com/Alchin1/shortlink.git
cd shortlink
cp .env.example .env          # optional: set JWT_SECRET etc.
docker compose up --build
```

Open <http://localhost:8080>.

### Local development

Requirements: JDK 21+, Maven 3.9+, Node.js 22+, Docker (for PostgreSQL and the integration tests).

```bash
# PostgreSQL
docker run -d --name shortlink-db -p 5432:5432 \
  -e POSTGRES_DB=shortlink -e POSTGRES_USER=shortlink -e POSTGRES_PASSWORD=shortlink postgres:16-alpine

# Backend API on :8080
mvn spring-boot:run

# Frontend dev server with hot reload on :5173 (proxies /api and short codes to :8080)
cd frontend && npm install && npm run dev
```

To build the single production jar: `cd frontend && npm run build && cd .. && mvn package`.

### Configuration

| Variable | Default | Description |
| --- | --- | --- |
| `DB_URL` | `jdbc:postgresql://localhost:5432/shortlink` | JDBC URL (for Neon add `?sslmode=require`) |
| `DB_USER` / `DB_PASSWORD` | `shortlink` | Database credentials |
| `JWT_SECRET` | random per start | **Required in production.** 32+ characters; signs sessions and keys the visitor hash |
| `PUBLIC_BASE_URL` | request origin | Public origin used in short URLs, e.g. `https://<your-service>.onrender.com`; on Render it defaults to the service URL |
| `COOKIE_SECURE` | `false` | Set `true` behind HTTPS |
| `JWT_TTL` | `7d` | Session lifetime |
| `SAFE_BROWSING_API_KEY` | empty | Enables Google Safe Browsing checks |
| `BLOCKED_DOMAINS` | empty | Extra comma-separated blocked domains |
| `MAIL_HOST` / `MAIL_PORT` | empty / `587` | SMTP server; enables email verification and password reset |
| `MAIL_USERNAME` / `MAIL_PASSWORD` | empty | SMTP credentials |
| `MAIL_FROM` | `MAIL_USERNAME` | Sender address |
| `RATE_LIMIT_ENABLED` | `true` | Toggle rate limiting |
| `DB_POOL_SIZE` | `5` | Hikari pool size |
| `PORT` | `8080` | HTTP port |

Secrets are only read from the environment; `.env` files are git-ignored.

**Email (free options).** Any SMTP provider works. For example, [Brevo](https://www.brevo.com/)'s free plan (300 emails/day; `MAIL_HOST=smtp-relay.brevo.com`) or a Gmail account with an [app password](https://support.google.com/accounts/answer/185833) (`MAIL_HOST=smtp.gmail.com`). Without `MAIL_HOST`, Shortlink runs normally and simply hides the email-based features.

## Testing

```bash
mvn verify                         # 156 backend tests: unit + integration (Testcontainers starts PostgreSQL)
cd frontend && npm test            # 41 Vitest unit/component tests
cd frontend && npx playwright test # 18 end-to-end browser tests (incl. accessibility audits) against the app on :8080
```

- **Backend unit tests:** link service rules (aliases, reserved words, expiry, collisions, ownership), URL safety (30+ malicious/invalid cases), user-agent parsing, visitor hashing, JWT validation, rate limiting, analytics ranges and time zones.
- **Backend integration tests** (real HTTP + PostgreSQL): registration/login, HttpOnly cookies, CSRF enforcement, bearer tokens, account deletion cascade, shortening and redirects, 404/410 handling, editing with cache invalidation, cross-user isolation, search/filter/sort/pagination, QR output, security headers, OpenAPI, and analytics correctness (bot exclusion, unique visitors, referrers, devices, time zones).
- **Security-focused tests:** session revocation after password changes, single-use and expiring email tokens, account-enumeration-safe responses, per-account lockout, password-protected links, CSV formula injection, QR color injection, cross-user access to every owner-only endpoint, and security headers.
- **End-to-end tests** (Chromium, desktop + mobile), including axe-core WCAG 2.2 AA audits of every page in light and dark mode: anonymous shortening with clipboard and QR download, unsafe URL feedback, full link lifecycle with real clicks, editing, pausing and deleting, list search/filter/sort, sign-out/sign-in, account deletion, theme persistence, navigation, API docs, mobile menu, password-protected links, CSV downloads, password changes that sign out other browsers, and keyboard navigation.

GitHub Actions runs the frontend tests and build, the backend suite, the Playwright suite against the packaged jar with PostgreSQL, and a Docker image build on every push and pull request.

## Deployment

Shortlink runs as one container plus PostgreSQL. The [live demo](https://shortlink-vxg8.onrender.com) uses this free-tier setup:

1. **Database:** create a free PostgreSQL project on [Neon](https://neon.tech) and note the host, database, user and password.
2. **App:** on [Render](https://render.com), create a **Blueprint** from this repository (`render.yaml` defines a free Docker web service with a health check and a generated `JWT_SECRET`).
3. Set the environment variables `DB_URL=jdbc:postgresql://<neon-host>/<db>?sslmode=require`, `DB_USER`, `DB_PASSWORD` and `PUBLIC_BASE_URL=https://<your-service>.onrender.com`.

Flyway creates the schema on first start. Render's free tier sleeps after inactivity, so the first request afterwards can take up to about a minute.

## Limitations and possible next steps

- Rate limits and the redirect cache are per instance (in memory). Horizontal scaling would move them to Redis or PostgreSQL-backed Bucket4j.
- Country-level analytics would need a GeoIP database or a CDN that supplies a country header.
- Email verification and password reset need an SMTP provider; the live demo does not configure one, so those features are hidden there.
- Login throttling, like the rate limits, is kept in memory per instance.
- Custom domains per user are not supported.

---

© 2026 Shortlink. Created by Alchin Daryabarijavad.
