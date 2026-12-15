# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Overview

NoteApp is a personal-notes web app: a Spring Boot 4 REST API (`backend/`, package `com.hirelens.noteapp`)
and a React 19 + Vite SPA (`frontend/`). Auth is a JWT in an HttpOnly cookie plus CSRF token; each user only sees their own
notes/account (admins see everything). Most docs and commit messages are in Spanish.

Branch flow: feature branches → `dev` (integration) → `main` via PR. Jenkins deploys `dev` → the DEV
stack and `main` → the PROD stack; any other branch only runs the validation stages.

## Commands

Toolchain (see README for exact dev versions): JDK 21, Maven 3.9+ (wrapper provided), Node 22.13+ (the dev machine and Jenkins agent stay on 22.13.0 — check `engines` before bumping frontend deps)/npm 10+, MySQL 8 (only for non-test runs).

### Backend (`backend/`, run via the Maven wrapper)
- Run the API: `./mvnw spring-boot:run` (serves `http://localhost:8080`)
- Full test suite: `./mvnw test` — uses an in-memory H2 DB (`src/test/resources/application.properties`), no MySQL needed
- Single test class: `./mvnw test -Dtest=JwtServiceTest`
- Single test method: `./mvnw test -Dtest=NoteControllerTest#methodName`
- Package: `./mvnw clean package`
- Use `./mvnw clean compile` (not incremental `compile`) when checking for compile errors — stale
  classes in `target/` can mask a broken source tree.

### Frontend (`frontend/`)
- Dev server: `npm run dev` (`http://localhost:5173`)
- Build: `npm run build` (runs `tsc -b` then `vite build`)
- Lint: `npm run lint` (clean; Jenkins and GitHub Actions block on it)
- Tests (watch): `npm run test` — Vitest + jsdom + Testing Library
- Tests (CI, one-shot): `npm run test:ci`
- Single test file: `npx vitest run src/pages/Login.test.tsx`
- All npm work happens in `frontend/`; there is no root `package.json`.

### Docker
Each side has its own compose file (`backend/docker-compose.yaml` = `db` + `backend`,
`frontend/docker-compose.yml` = `frontend`), always run **together as one stack**: every host port, the
DB name, the JWT secret and the CORS origins come from an env file, and the same pair of files is
parameterized into a DEV and a PROD stack. Always pass all three of `--env-file`, `-p` and both `-f`s —
a missing `-p` silently targets a different project's containers/volume, and a missing `--env-file`
fails on `${APP_JWT_SECRET:?}` / `${MYSQL_ROOT_PASSWORD:?}`.
```
docker compose --env-file backend/.env.dev  -p noteapp-dev  -f backend/docker-compose.yaml -f frontend/docker-compose.yml up --build -d
docker compose --env-file backend/.env.prod -p noteapp-prod -f backend/docker-compose.yaml -f frontend/docker-compose.yml up --build -d
```
List the backend file first: the frontend service's build context is `../frontend`, resolved relative to
the **first** `-f`'s directory. `noteapp-network` and the `noteapp-db-data` volume are declared in both
files (not external) so Compose namespaces them per `-p` — DEV and PROD get separate networks and
separate MySQL data.

| Stack | project | frontend | backend | MySQL | DB |
|---|---|---|---|---|---|
| DEV  | `noteapp-dev`  | `:5173` | `:8080` | `:3307` | `noteapp_dev` |
| PROD | `noteapp-prod` | `:5174` | `:8082` | `:3308` | `noteapp_prod` |

The `db` healthcheck is `mysqladmin ping --protocol=TCP` (TCP, not the socket — the socket answers
before MySQL really accepts connections); `backend` waits on it via `depends_on: condition: service_healthy`.
In Docker the frontend is nginx serving the built SPA and proxying `/api/` → `backend:8080`, so browser
traffic is same-origin and CORS doesn't apply (the Vite dev server proxies `/api` for the same reason); nginx also sets `X-Real-IP` (what the rate limiter reads)
and a strict CSP.

`frontend/nginx.conf` details that are easy to break: nginx listens on `5173` inside the container (the
host port is mapped from `FRONTEND_HOST_PORT`). The upstream is a variable (`set $backend_upstream`) used
with Docker's DNS `resolver 127.0.0.11`, so nginx still starts when `backend` is down and finds the
backend again after that container is recreated. Don't inline it as a literal `proxy_pass http://backend:8080`.
Security headers are repeated in both `location /` and `location /assets/`, because nginx doesn't inherit
`add_header` into a location that sets its own. Add any new header to both. The CSP lives in `$csp`
(`connect-src 'self'`, fonts only from Google Fonts), so a new external script/font/image/API origin
must be allowed there or the browser blocks it silently.

Both Dockerfiles are multi-stage, run as non-root users, and keep dependencies out of the image layers.
The frontend installs in its own layer (`package*.json` → `npm ci`) before copying the source. The
backend has no separate dependency step: with the cache mount it would only add time. Dependency
downloads use BuildKit cache mounts (`RUN --mount=type=cache` on `/home/spring/.m2` and `/home/node/.npm`),
so builds need BuildKit (always used by `docker compose` v2). Those caches live in the host's
builder, and `docker builder prune` wipes them. The mount `uid`/`gid` must match the build user:
`spring` is pinned to 1001, `node` is 1000.

The backend build uses the `maven` image's `mvn` rather than `mvnw`, and compiles with
`-Dmaven.test.skip=true` because Jenkins already ran the tests. It copies `application.properties.example`
→ `application.properties`, so runtime config comes from the env file. The jar is unpacked with
`-Djarmode=tools extract --layers` and started via `JarLauncher`, so a code-only change rewrites just
the `application/` layer. The `.dockerignore` files exclude tests, docs and the Docker files, so editing
them doesn't bust the build cache.

### CI (GitHub Actions)
`.github/workflows/ci.yml` runs on PRs to and pushes on `dev`/`main`: backend tests; frontend lint, tests, build and a
blocking `npm audit --omit=dev --audit-level=high`; `docker compose config` for both stacks with dummy secrets. It never
deploys. `.github/dependabot.yml` opens PRs against `dev`.

### CI/CD (Jenkins)
Root `Jenkinsfile` is a declarative pipeline on a **Windows** agent with Git/Docker/Java/Node on PATH
(all steps are `bat`/`powershell`), deploying to the same host it builds on. It runs **validation on
every branch**, then deploy stages gated by `when { branch }`:

1. `Checkout`
2. `Backend Test` — `backend/ mvnw.cmd test`, publishes `backend/target/surefire-reports/*.xml` via `junit`
3. `Frontend Validation` — `npm ci` → `npm run lint` → `npm run test:ci` → informational `npm audit` on every branch, then `npm run build` only on
   branches other than `dev`/`main` (there `Docker Build` compiles the frontend inside the image instead). Most of this stage's time is cold disk reads of
   the freshly installed `node_modules` (jsdom startup), not the tests; Vitest worker count doesn't change it.
   Vitest 4 gives each fork a hard-coded 60s to start, so on a new/cold workspace the forks can fail with
   `Timeout waiting for worker to respond` ("no tests"); the stage pre-imports `jsdom`/`vitest`/`@testing-library/react`
   in one `node` process first to warm the disk cache. Keep that step if you touch the stage. For the same
   reason `vite.config.ts` sets `testTimeout: 60000` (per-keystroke `userEvent.type` tests exceed the 5s default there).
4. `Configurar entorno Docker` (`dev`/`main` only) — writes `backend/.env.dev` or `backend/.env.prod`
   from three per-environment `Secret text` credentials (`noteapp-{dev,prod}-{jwt-secret,admin-password,mysql-root-password}`)
   plus branch-derived DB name/ports/CORS origin/cookie name, so every later compose call resolves.
5. `Docker Build` → `Stop Previous Version` (`down`, **no `-v`**, so MySQL data survives) → `Deploy`
   (`up --no-build -d`) → `Health Check`, each duplicated as a `DEV` (branch `dev`) and `PROD` (branch `main`) variant.
6. `GitHub Release PROD` (`main` only, after the PROD health check) — via the GitHub REST API (`Secret text`
   credential `github-release-token`, fine-grained, Contents: write) creates a Release + tag on the deployed
   commit, bumping the patch of the latest Release (`v1.0.0` → `v1.0.1`) with auto-generated notes. Skips if the
   commit is already the latest Release. Minor/major bumps are done by hand in GitHub; the pipeline continues from there.

The generated env file is deleted in `post { always }`. Health checks (shared `healthCheck()` function at the top of
the Jenkinsfile) poll `docker inspect` for the `db` container's `healthy` state, then the backend's
`/actuator/health` and the frontend root, dumping `docker compose logs --tail=100` before throwing.
Changing ports, credential ids or the env-file layout means editing the Jenkinsfile's `Configurar entorno
Docker` script, the `.env.*.example` templates and the README table together.
See the README's "Jenkins" section for local-Jenkins setup (runs on `:8081` — `:8080`/`:8082` are the app).

## Configuration you must provide

- **Backend (local run)**: `backend/src/main/resources/application.properties` is gitignored — copy it
  from `application.properties.example`. Every value there is `${ENV_VAR:default}`, so the same file
  works locally and in Docker. Only `app.jwt.secret` (env `APP_JWT_SECRET`, min 32 chars) has no
  default and is required. Optional `APP_ADMIN_PASSWORD` seeds `admin@noteapp.com` as an `ADMIN` on
  first boot; if unset, no admin exists.
- **Backend (Docker)**: `backend/.env.dev` / `backend/.env.prod`, both gitignored — copy from
  `.env.dev.example` / `.env.prod.example` (`.env` / `.env.example` is the older single-stack variant).
  They carry `APP_JWT_SECRET`, `MYSQL_ROOT_PASSWORD` (both required, no default), `MYSQL_DATABASE`,
  `MYSQL_HOST_PORT`, `BACKEND_HOST_PORT`, `FRONTEND_HOST_PORT`, `APP_CORS_ALLOWED_ORIGINS`, `APP_AUTH_COOKIE_NAME`, `APP_AUTH_COOKIE_SECURE`, `APP_ADMIN_PASSWORD`.
  The cookie name must differ between DEV and PROD: browsers share `localhost` cookies across ports.
- **Frontend**: `.env` with `VITE_BASE_URL` (template: `frontend/.env.example`; always
  `/api`, since a cross-origin URL would lose the session cookie). In Docker it's a build arg baked in at image build time
  (`frontend/Dockerfile`, default `/api` for the nginx proxy) — not a runtime variable, so changing it
  requires a rebuild.

## Backend architecture

- **Spring Boot 4.0.5 / Spring 7 / Security 7 / Jackson 3.** Several packages and starters differ from
  Boot 3 — see the `spring-boot-4-gotchas` memory. Key ones: web starter is `spring-boot-starter-webmvc`,
  the runtime `ObjectMapper` is `tools.jackson.databind.ObjectMapper`, error props are `spring.web.error.*`,
  test slices are split starters (`spring-boot-starter-webmvc-test`, `-data-jpa-test`, `-security-test`).
- **Auth flow**: `/api/users/login` + `/register` return `{ user }` and set the JWT as a cookie (`AuthCookieService`:
  HttpOnly, Secure, SameSite=Strict, Path=/api); `/logout` expires it and `/me` restores the session. `JwtService` mints
  HS256 tokens (1h, no refresh, no revocation) with claims `sub`=user id, `role`, `email`, `nickname`, `jti`.
  `SecurityConfig` is a stateless oauth2-resource-server: `role` claim mapped to `ROLE_*`, `sub` as principal name.
  Public: login, register, logout, all `OPTIONS` and `GET /actuator/health`; everything else is `authenticated()`.
- **CSRF**: `csrf.spa()` (cookie `XSRF-TOKEN`, header `X-XSRF-TOKEN`); login/register are exempt. `CookieTokenFilter` copies
  the cookie into an `Authorization` header and **must stay after `CsrfFilter`**: Spring skips CSRF for any request whose
  `BearerTokenResolver` finds a token, so moving it earlier or using a cookie-reading resolver silently disables CSRF
  (`CookieSessionTest` pins this). A real `Authorization: Bearer` header still works, without CSRF. The filter skips
  login/register/logout because an invalid token is rejected even on public routes.
- **CORS**: `corsConfigurationSource` bean in `SecurityConfig`, origins from `app.cors.allowed-origins`
  (env `APP_CORS_ALLOWED_ORIGINS`, comma-separated, no trailing slash). Credentials off — the cookie is only
  used same-origin — so only `Authorization`/`Content-Type` are allowed headers. Browsers
  always reach the API same-origin (nginx in Docker, Vite proxy locally).
- **Authorization**: method-level via `@EnableMethodSecurity`. Controllers use
  `@PreAuthorize("@authz.isSelfOrAdmin(#userId, authentication)")` (or `#id`) — the `authz` bean is
  `security/AuthorizationService`. The `#userId`/`#id` SpEL depends on `-parameters` bytecode, configured
  in `pom.xml`'s compiler plugin — don't remove it. Notes are additionally scoped at the query layer:
  every `NoteService` note operation takes `userId` and goes through `getNoteForUser` (`findByIdAndUserId`), so a mismatched path can't leak or modify a note.
- **Rate limiting**: `security/RateLimitFilter` (Bucket4j + Caffeine, per client IP): 5 `/login` per 15 min, 10 `/register`
  per hour, 100 req/min otherwise. Paths are matched with `PathPatternRequestMatcher` (decoded URI; comparing
  `getRequestURI()` was bypassable with `%6Cogin`). `ClientIpResolver` trusts `X-Real-IP` only with
  `app.ratelimit.trust-proxy-headers=true` (set in Compose, where the backend port is bound to `127.0.0.1`).
  Wired via `addFilterAfter(..., CorsFilter.class)`; the `FilterRegistrationBean` is disabled so it isn't also
  registered as a plain servlet filter. No per-account lockout (deferred).
- **Responses & errors**: reads return DTOs; edit/toggle/delete and every error use the `responses/Response<T>` envelope
  (`{ success, message, data }`). Services throw `ResourceNotFoundException` (404) or `BusinessException` (400), whose
  messages reach the client; `GlobalExceptionHandler` answers anything else with a generic text, so never rely on a raw
  `RuntimeException` message. Filters write errors through `ErrorResponseWriter`.
- **Pagination**: listings return `PageResponse` (`{ content, page, size, totalElements, totalPages }`); max size comes from
  `spring.data.web.pageable.max-page-size`. `NoteService` fixes the order and discards the client's `sort`.
- **Persistence**: JPA/Hibernate against MySQL (`ddl-auto=update`). Entities `models/User` and `models/Note`
  (lazy `@ManyToOne` user) are never serialized: use DTOs in `dto/` and the hand-written `NoteMapper`. No `@Data` on entities
  (circular `hashCode`). Length limits live in `models/FieldLimits`, shared by columns and DTO validation (the frontend
  mirrors them in `src/constants.ts`). `open-in-view` is off. `ddl-auto=update` widens
  existing columns but does not add unique constraints to existing tables (see the README upgrade steps). Dependencies are constructor-injected.
- **Config properties**: `config/JwtProperties` (`app.jwt.*`), `config/RateLimitProperties` (`app.ratelimit.*`),
  `config/AuthCookieProperties` (`app.auth.cookie.*`),
  bound via `@EnableConfigurationProperties` in `SecurityConfig`. `config/DataInitializer` seeds the admin.
- **Hardening in `application.properties`**: `spring.web.error.*` all off (no message/stacktrace/exception
  leakage in error bodies — tests asserting on error text must not rely on it) plus anti-DoS Tomcat caps
  (`server.tomcat.max-connections`/`threads.max`/`connection-timeout`, `server.max-http-request-header-size`).
  `spring.docker.compose.enabled=false` — the `spring-boot-docker-compose` dependency is on the classpath,
  so without this the app would try to start its own Compose stack on boot.
- **Tests** live under `src/test/.../{services,controllers,security,integration}` and run on H2
  (`src/test/resources/application.properties`, own JWT secret) — no MySQL/env needed. `services/*`
  are Mockito unit tests; `controllers/*` are `@SpringBootTest` + `MockMvc` + `SecurityMockMvcRequestPostProcessors.jwt()`
  (not `@WebMvcTest` — the JWT `SecurityConfig` pulls in the rate-limit filter and decoder and won't
  slice cleanly); `security/*` + `integration/*` are full `@SpringBootTest`. Cross-user note access:
  wrong path → 403 (`@PreAuthorize`), own path but someone else's note → 404 (`getNoteForUser` filters).
  The test properties raise the global rate limit to 10000/min so unrelated tests don't hit 429, but keep
  the login limit at 5/15min for `security/RateLimitTest` — don't "fix" a 429 by raising that one.

## Frontend architecture

- **React 19, Vite 8, React Router 7, Tailwind 4, TypeScript.** Entry `src/main.tsx` → `src/App.tsx`.
  UI uses `react-hot-toast` for notifications and `lucide-react` for icons.
- `context/AuthContext.tsx` (provider) and `context/useAuth.ts` (hook) expose `{ user, loading, isAdmin }`. The session is
  restored with `GET /users/me`; nothing is kept in `localStorage`. `components/ProtectedRoute.tsx` waits for `loading`.
- All API calls go through `src/api/` — components never call `fetch`. `client.ts` adds the CSRF header, throws `ApiError`
  (with `userMessage` only for 4xx) and ends the session on `401`. `hooks/useNotes.ts` owns note loading, paging and changes.
- Colors are Tailwind tokens declared in `@theme` (`src/index.css`); `AuthLayout`/`FormField`/`SubmitButton` are shared by
  login and register.
- Routes: `/` (HomePage), `/login`, `/register`, `/notes` (protected); unknown paths redirect to `/`.
- `vite.config.ts` doubles as the Vitest config; `src/test/setup.ts` registers jest-dom and auto-cleanup.

## API endpoints

All require a session (cookie, or `Authorization: Bearer`) except `POST /api/users/{login,register,logout}`.
- Users: `GET|PUT|DELETE /api/users/{id}`, `GET /api/users/me`, `POST /api/users/logout`,
  `PATCH /api/users/{id}/password` (`currentPassword` required unless an admin changes someone else's)
- Notes: `GET /api/notes/users/{userId}/active` (`?active=true|false` optional — omit for all notes; `page`/`size`),
  `GET|PUT|DELETE /api/notes/users/{userId}/notes/{noteId}`, `POST /api/notes/users/{userId}/notes`,
  `PATCH .../{noteId}/toggle-active`, `GET /api/notes/users` (ADMIN only)

## History note

Before JWT, the API identified users with an `X-User-Id` header. Code or tests on older branches that
use that header, `UserService.isAdmin` or `authenticateUser` are pre-JWT and need porting (merge
4dc4850 broke `NoteController` this way; fixed 2026-09-02). Today `UserService.authenticate` returns
`Optional<User>`.
