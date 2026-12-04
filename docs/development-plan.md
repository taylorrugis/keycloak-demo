# Development plan and record

This document records how the Meridian Identity Portal was planned and built with Claude Code, for
review and as a worked example of the process:

1. [The original request](#1-the-original-request)
2. [Planning process](#2-planning-process)
3. [Decision log](#3-decision-log): every question asked during planning, and the answer chosen
4. [The approved plan](#4-the-approved-plan), reproduced unchanged
5. [Implementation record](#5-implementation-record): deviations from the plan, issues found and
   fixed, verification results, and what was **not** verified

---

## 1. The original request

> This is a new project, it will be a spring boot webapp to demonstrait authentication with
> Keycloak, the open source authentication platform. The app will have a back end and a front end,
> using an H2 database for tracking login information. The minimum required would be an
> unauthenticated landing page, a login page, and an authenticated home page with information about
> the logged in user. This will be for a professional client demo, so the UI must look slick, and
> the wording professional. The keycloak server should be setup and run via docker. Lets now make a
> full plan for this project, you can grillme so that we can come up with an exact plan, ask
> detailed questions about how it should work.

**Starting point:** a fresh Spring Initializr project in `keycloak-demo/` (Spring Boot 4.2.0,
Java 25, Maven, package `com.tr.keycloakdemo`) with H2, the H2 console, Lombok, DevTools and Docker
Compose support. `compose.yaml` was empty, and there were no web, security or template
dependencies.

---

## 2. Planning process

Claude Code worked in **plan mode**, which allows reading but no edits. It used a structured
"grilling" interview:

- Inspect the repository first, and look up facts (versions, existing setup) rather than asking.
- Map the decisions as a tree, and in each round ask every question whose prerequisites are
  already settled.
- Give a recommended answer for every question; the user decides.
- Recompute the open questions after each round, until no decision is left unmade.

Planning took **24 questions in five rounds**. Fundamental choices came first, such as the
front-end architecture, how login works and branding. Detailed choices that depended on them came
after, such as page contents, error handling and documentation. The approved plan followed.

---

## 3. Decision log

"Recommended" is the answer Claude proposed. Where the user's choice differed, it is noted.

### Round 1 — architecture and scope

| # | Question | Options considered | Decision |
|---|---|---|---|
| Q1 | How should the front end be built? | Thymeleaf server-rendered; React/Vite SPA; hybrid | **Thymeleaf** with Spring Security's OAuth2 client; tokens stay server-side (recommended) |
| Q2 | Who renders the login page? | Keycloak hosted with custom theme; Keycloak default look; in-app form (direct grant) | **Keycloak hosted login with a custom theme** (recommended) |
| Q3 | Whose branding? | Fictional product; client's; own company's | **Fictional product** (recommended) |
| Q4 | What login information is tracked in H2? | Login and logout events with details; logins only; last login and count only | **Login and logout events**: user, type, time, IP, user agent, session ID (recommended) |

### Round 2 — infrastructure and extras

| # | Question | Options considered | Decision |
|---|---|---|---|
| Q5 | How is Keycloak set up? | Auto-imported realm (resets on recreate); imported plus persistent Postgres; manual setup | **Auto-imported realm** in Docker Compose, dev mode, port 8180, pinned version, seeded users (recommended) |
| Q6 | Which extras beyond the minimum? | Roles and admin page; token inspector; registration and account console; MFA (OTP); social login | **Roles and admin page, token inspector, registration and account console**. No MFA, no social login (matches recommendation) |
| Q7 | How is the demo started? | App local with auto-started Compose; everything in Docker; both | **App runs locally; Spring Boot's Docker Compose support starts Keycloak** (recommended) |
| Q8 | How does H2 store data? | File-based with admin-only console; in-memory; file-based with open console | **File-based in `./data`, console admin-only** (recommended) |

### Round 3 — testing and visual direction

| # | Question | Options considered | Decision |
|---|---|---|---|
| Q9 | How deep should testing go? | Unit and mocked-OIDC MVC tests; plus Testcontainers Keycloak | **Unit and mocked-OIDC MVC tests**, no new test dependencies (recommended) |
| Q10 | Visual style? | Light SaaS; dark premium; both with toggle | **Light SaaS**: Inter, indigo/navy accent, soft shadows, subtle gradient (recommended) |
| Q11 | How is CSS handled? | Hand-written design system; Bootstrap via WebJars; Tailwind | **Hand-written CSS**, no build step, no new dependency (recommended) |
| Q12 | Product name and English variant? | Meridian or Aegis Access, US or UK English | **"Meridian Identity Portal", UK English** |

### Round 4 — page content and behaviour

| # | Question | Options considered | Decision |
|---|---|---|---|
| Q13 | Landing page contents? | Hero and feature cards; how-it-works flow; demo credentials panel; tech-stack footer | **All four** |
| Q14 | Home page layout? | Dashboard cards and tabs; single long page; sidebar app shell | **Dashboard**: profile card, stats row, tabs for activity / ID token / access token (recommended) |
| Q15 | What does the token inspector show? | Claims and raw JWT; claims only; pretty JSON only | **Labelled claims and a collapsible raw JWT** with copy; never the refresh token (recommended) |
| Q16 | Edge cases and errors? | Full polish; basic | **Full polish**: branded 403/404/500, "identity service unavailable" page, silent re-login, "Go to dashboard" when signed in (recommended) |

### Round 5 — admin, users, navigation, sign-out, dependencies, docs

| # | Question | Options considered | Decision |
|---|---|---|---|
| Q17 | Admin page contents? | Stats and filterable log; table only; plus chart | **Stat tiles and a filterable, paginated log**, with console links (recommended) |
| Q18 | Seeded demo users? | Two personas; three personas; generic accounts | **`olivia.bennett` (admin) and `daniel.hughes` (user)** (recommended) |
| Q19 | Navigation and theme scope? | Top nav, login and registration themed; also theme the account console | **Top nav; theme login, registration, error and logout pages; account console stays stock** (recommended) |
| Q20 | Sign-out behaviour? | RP-initiated single sign-out; plus back-channel logout; app-only logout | **RP-initiated single sign-out** with a confirmation banner (recommended) |
| Q21 | Approve these dependencies? | First-party Spring starters only; plus a user-agent library | **First-party starters only**; user-agent parsing hand-written (recommended) |
| Q22 | Documentation? | README and presenter script; README only | **README and presenter script** (recommended) |
| Q23 | Date and time format? | Relative with UK absolute tooltip; absolute only | **Relative with UK absolute tooltip**, `Europe/London` (recommended) |
| Q24 | Responsiveness and accessibility? | Responsive and WCAG AA; desktop only | **Responsive, keyboard navigable, WCAG AA** (recommended) |

---

## 4. The approved plan

Reproduced exactly as approved before development began. Section 5 records where the build
differed from it.

> ### Context
> A professional client demo showing OIDC authentication with Keycloak. Starting point is a fresh
> Spring Initializr skeleton at `keycloak-demo/` (Boot 4.2.0, Java 25, Maven, package
> `com.tr.keycloakdemo`; has H2, h2console, Lombok, devtools, docker-compose support; `compose.yaml`
> empty; no web/security deps). Outcome: one-command start, slick branded UI (UK English), public
> landing page → Keycloak-hosted themed login → authenticated dashboard with user info, token
> inspector and login history stored in H2, plus an admin-only area.
>
> ### Decisions (settled in grilling session)
> | # | Decision |
> |---|---|
> | Frontend | Thymeleaf server-rendered + Spring Security `oauth2Login` (confidential client, auth code flow); tokens stay server-side |
> | Login | Keycloak hosted login with custom `meridian` login theme (login, register, error, logout-confirm). Account console stays stock |
> | Brand | Fictional "Meridian Identity Portal", UK English copy, light SaaS style: Inter, deep indigo/navy accent, soft shadows, subtle gradient hero |
> | CSS | Hand-written design system (CSS variables), no build step; shared tokens reused by Keycloak theme |
> | Tracking | H2 rows per LOGIN/LOGOUT: sub, username, email, type, timestamp, IP, user agent, session id |
> | Keycloak | Docker Compose, `start-dev`, port 8180, pinned image tag, realm `demo` auto-imported from committed JSON; resets on recreate |
> | Extras | Roles (`user`, `admin`) + admin page; token inspector; self-registration; link to account console. No MFA, no social |
> | Run | `./mvnw spring-boot:run` / IntelliJ; Spring Boot docker-compose support starts Keycloak |
> | H2 | File-based `./data`; `/h2-console` admin-only |
> | Tests | Unit + MVC slice tests with `spring-security-test` `oidcLogin()`; no Testcontainers |
> | Landing | Hero + 4 feature cards (Single sign-on, Role-based access, Centralised identity, Audit trail), 3-step "How it works" flow, dismissible demo-credentials panel, tech-stack footer |
> | Home | Welcome + profile card (initials avatar, name, username, email + verified badge, role chips); stats row (last sign-in, total sign-ins, session started); tabs: Recent activity (10) / ID token / Access token |
> | Tokens | Claims table with friendly labels + readable times, collapsible raw JWT with copy button; never the refresh token |
> | Errors | Branded 403/404/500 + "identity service unavailable" page; expired session → silent re-login; authenticated user on landing sees "Go to dashboard" |
> | Admin | Stat tiles (unique users, sign-ins today, last 7 days), all-users activity table with user/event filter + pagination, links to H2 console and Keycloak admin console |
> | Users | `olivia.bennett` (admin+user), `daniel.hughes` (user); emails `@meridian.example`; shared demo password documented |
> | Nav | Top bar: logo, Dashboard, Admin (admins only), avatar menu → Account settings (Keycloak account console), Sign out |
> | Sign-out | RP-initiated: record LOGOUT → end Keycloak session → landing with "You have been signed out securely." banner. No back-channel |
> | Deps | Add only first-party starters: web, security, oauth2-client, thymeleaf, thymeleaf-extras-springsecurity (verify artifact name for Security 7), data-jpa, validation, spring-security-test. Hand-written UA helper |
> | Docs | README (prereqs, start, URLs, users, architecture diagram) + `docs/demo-script.md` talk track |
> | Time | Relative ("3 minutes ago") with UK absolute tooltip ("4 Dec 2026, 14:32 GMT"); zone `Europe/London`, configurable |
> | A11y | Desktop-first responsive to phone; keyboard navigable; WCAG AA contrast; visible focus |
>
> ### Layout
> ```
> keycloak-demo/
>   compose.yaml                      # keycloak service, healthcheck, volume mounts
>   .env.example                      # KEYCLOAK_CLIENT_SECRET, KEYCLOAK_ADMIN creds (.env gitignored)
>   keycloak/realm/demo-realm.json    # realm, client, roles, users, mappers, loginTheme=meridian
>   keycloak/themes/meridian/login/   # theme.properties, resources/css, img, template overrides (.ftl)
>   docs/demo-script.md
>   src/main/java/com/tr/keycloakdemo/
>     config/      SecurityConfig, KeycloakAuthoritiesMapper, KeycloakLogoutSuccessHandler, AppProperties
>     audit/       LoginEvent (entity), LoginEventType, LoginEventRepository, LoginAuditService,
>                  LoginSuccessListener, AuditLogoutHandler
>     token/       TokenInspectorService, TokenClaimView
>     web/         LandingController, DashboardController, AdminController, GlobalErrorHandling
>     support/     UserAgentDescriber, RelativeTimeFormatter, ClientIpResolver
>   src/main/resources/
>     application.properties
>     templates/   fragments/layout.html (head, nav, footer), index.html, dashboard.html, admin.html,
>                  error/403.html, 404.html, 500.html, error/idp-unavailable.html
>     static/      css/meridian.css, js/app.js (tabs, copy, dismiss, relative times), img/logo.svg
> ```
>
> ### Implementation steps
> 1. **pom.xml** — add the starters above; keep Lombok/devtools/compose. Package-level `.gitignore` adds `data/`, `.env`.
> 2. **compose.yaml** — `quay.io/keycloak/keycloak:<latest stable, pinned>`; `start-dev --import-realm
>    --health-enabled=true`; port `8180:8080`; mounts realm dir to `/opt/keycloak/data/import` and
>    theme to `/opt/keycloak/themes/meridian`; theme caching off; bootstrap admin from `.env`;
>    healthcheck on management port. App props: `spring.docker.compose.lifecycle-management=start-only`
>    so devtools restarts don't bounce Keycloak.
> 3. **Realm JSON** — realm `demo` (display name "Meridian ID"), `registrationAllowed=true`,
>    `loginTheme=meridian`, client `keycloak-demo-app` (confidential, standard flow only, redirect
>    `http://localhost:8080/login/oauth2/code/keycloak`, post-logout redirect `http://localhost:8080/*`,
>    secret `${KEYCLOAK_CLIENT_SECRET}` via Keycloak env substitution), realm roles `user`/`admin`
>    (default role `user` for registrants), protocol mapper putting realm roles into ID token claim
>    `roles`, the two seeded users.
> 4. **Security config** — explicit provider endpoints (authorization/token/jwk/userinfo) rather than
>    `issuer-uri`, so the app starts even if Keycloak is down; end-session URL built by
>    `KeycloakLogoutSuccessHandler` (`id_token_hint` + `post_logout_redirect_uri=/?signedOut`).
>    `KeycloakAuthoritiesMapper` maps `roles` claim → `ROLE_*`. Rules: permit `/`, static assets,
>    `/error/**`; `/admin/**` and `/h2-console/**` → `ROLE_ADMIN`; rest authenticated. H2 console:
>    frame-options sameOrigin + CSRF ignored for its path only. Logout is POST with CSRF.
>    Client secret read from `KEYCLOAK_CLIENT_SECRET`, with `spring.config.import=optional:file:.env[.properties]`.
> 5. **Audit** — `LoginSuccessListener` on `InteractiveAuthenticationSuccessEvent` (OIDC) records
>    LOGIN with IP (`ClientIpResolver`), UA and `sid` claim; `AuditLogoutHandler` records LOGOUT
>    before session invalidation. `LoginAuditService` exposes: recent events for user, count, last
>    previous sign-in, admin stats, paged/filtered query (Spring Data derived queries/Specification —
>    no string SQL). H2 file URL `jdbc:h2:file:./data/meridian`, `ddl-auto=update`.
> 6. **Token inspector** — `@RegisteredOAuth2AuthorizedClient` for access token, `OidcUser` for ID
>    token; decode header/payload (Base64URL + Jackson), map known claims to friendly labels
>    (`exp`, `iat`, `auth_time` → UK time), raw JWT in collapsed `<details>`.
> 7. **Controllers/templates** — landing (signed-in variant + signed-out banner), dashboard, admin
>    (filter via validated query params, page size 20), error pages via `error/` templates;
>    `GlobalErrorHandling` maps OAuth2 token-endpoint/connection failures to `idp-unavailable`.
>    All copy UK English, professional tone; Thymeleaf escaping throughout.
> 8. **Design** — `meridian.css`: tokens (colours, spacing, radii, shadows, Inter type scale),
>    components (nav, buttons, cards, stat tiles, chips, tabs, tables, badges, banners, empty states),
>    responsive breakpoints, focus rings, AA contrast. Inline SVG logo + feature icons. Minimal
>    vanilla `app.js`.
> 9. **Keycloak theme** — parent `keycloak`, import shared colour tokens, Meridian logo, restyled
>    login/register cards on the same gradient; message overrides for UK English copy.
> 10. **Tests** — `UserAgentDescriber`, `RelativeTimeFormatter`, `TokenInspectorService`,
>     `LoginAuditService` (data-JPA slice), `KeycloakAuthoritiesMapper`; `@WebMvcTest` with
>     `oidcLogin()` for: landing public, dashboard requires auth, admin forbidden for `user` /
>     allowed for `admin`, logout records event. Update existing context test so it doesn't need Keycloak.
> 11. **Docs** — README + `docs/demo-script.md`.
>
> ### Verification
> - `./mvnw test` passes.
> - `./mvnw spring-boot:run` → Keycloak container starts healthy, realm imported.
> - Browser walkthrough (Chrome via claude-in-chrome or manual): landing renders → Sign in →
>   themed Keycloak page → log in as `daniel.hughes` → dashboard shows profile, stats, activity,
>   tokens; `/admin` → branded 403 → sign out → Keycloak session ended (re-sign-in prompts for
>   credentials) → banner shown. Repeat as `olivia.bennett`: admin page stats/filter/pagination,
>   H2 console reachable. Register a new user → lands on dashboard with `user` role.
> - Stop Keycloak, click Sign in → "identity service unavailable" page. Check 404 page.
> - Check at phone width and keyboard-only navigation.

---

## 5. Implementation record

### 5.1 Facts confirmed before coding

The plan flagged these to check, so they were checked against the local Maven repository and the
container registry rather than assumed:

| Item | Finding |
|---|---|
| Thymeleaf security extras for Security 7 | Boot 4.2 still manages `thymeleaf-extras-springsecurity6` (3.1.7) |
| Starter names | Boot 4 uses modular starters: `spring-boot-starter-webmvc`, `spring-boot-starter-security-oauth2-client`, and `-test` starters |
| Latest Keycloak | `quay.io/keycloak/keycloak:26.8.2`, pinned in `compose.yaml` |
| Spring Security 7.2 APIs | `ClientRegistration` supports `issuerUri`, `providerConfigurationMetadata` and `ClientSettings.requireProofKey` |
| JSON library | Boot 4 uses Jackson 3 (`tools.jackson.*`) |

### 5.2 Deviations from the plan

| Plan | What was built | Why |
|---|---|---|
| Starters `web`, `oauth2-client`, `spring-security-test` | `webmvc`, `security-oauth2-client`, plus `webmvc-test`, `security-test`, `data-jpa-test` | Boot 4's renamed first-party equivalents; no third-party additions |
| Provider endpoints in properties, plus a custom `KeycloakLogoutSuccessHandler` | A `ClientRegistrationRepository` bean with explicit endpoints, `issuerUri` and `end_session_endpoint` metadata; Spring's standard `OidcClientInitiatedLogoutSuccessHandler` | Keeps issuer validation without startup discovery, and removes custom logout code |
| — | PKCE (S256) required by both app and Keycloak client | Current OAuth best practice, even for confidential clients |
| `LoginSuccessListener` on an application event | `LoginAuditSuccessHandler` (authentication success handler) | Direct access to the request for IP and user agent; audit failures are logged without blocking sign-in |
| `GlobalErrorHandling` mapping token failures to the unavailable page | `SignInController` with an `IdentityProviderStatus` reachability check, and an OAuth2 failure handler sending users to `/sign-in/problem` | A browser redirect to an unreachable Keycloak can't be caught server-side, so the check runs before redirecting |
| `AppProperties` | `MeridianProperties` (validated record) and `MeridianConfig` (`Clock` bean) | Typed configuration, and testable time |
| `error/500.html` | `error/5xx.html`, a generic `error.html`, and `sign-in-problem.html` | Covers every 5xx status, 400s from validation, and cancelled sign-ins |
| Theme with `.ftl` template overrides; theme caching flags | CSS and message overrides only; logo drawn in CSS; `displayNameHtml` simplified; caching flags dropped | Survives Keycloak upgrades; the HTML sanitiser restricts markup; `start-dev` already disables caching |
| `app.js` updates relative times | Relative times rendered on the server | Simpler; refreshed on every page load |
| — | Self-hosted Inter font | The demo must not depend on internet access or a CDN |
| — | Demo password from the `DEMO_USER_PASSWORD` variable in `.env`, shared by the realm import and the landing page | No hardcoded passwords |
| — | `ClientDetails` record passed to `LoginAuditService` | Keeps the service independent of the web layer |
| — | Generated Initializr classes reformatted to 2-space indentation | Consistency with the project's coding guidelines |
| Project in a `keycloak-demo/` subfolder of the repository (as committed initially) | Flattened to the repository root after the owner reviewed the structure; the two `.gitignore` files merged, and the duplicate sub-project README removed | A single-application repo doesn't need the nesting (`keycloak-demo/keycloak-demo`), and it added a `cd` step and a working-directory pitfall in the IDE. Paths in sections 1–4 refer to the original layout. |

### 5.3 Issues found during development and fixed

| # | Found by | Issue | Fix |
|---|---|---|---|
| 1 | First real start | Realm import failed: defining realm roles replaced the built-in `offline_access` and `uma_authorization` roles that the default role refers to | Declared both roles in `demo-realm.json` |
| 2 | Tests | The dashboard threw an exception when the access token was opaque rather than a JWT | Token panel shows an explanatory empty state; test added |
| 3 | Tests | The sign-out test fell back to `/`, because `oidcLogin()` uses a registration named `test` | Test uses the real `keycloak` registration; fallback target set to `/?signedOut` |
| 4 | Template review | Apostrophes in copy broke Thymeleaf string literals | Switched copy to typographic apostrophes (’) |
| 5 | Template review | `th:replace` on an `<svg>` dropped its `class` | Icons styled through their parent element |
| 6 | Code review against the guidelines | Audit log lines included usernames (personal data) | Logs record the Keycloak subject ID instead |
| 7 | Screenshot review (phone width) | Dashboard cards overflowed horizontally because of long unbreakable token values | `min-width: 0` on grid children |
| 8 | Screenshot review | Hero illustration initials had low contrast; uneven "Meridian ID" spacing; cramped login card footer | CSS selector scoped; spacing adjusted |

### 5.4 Verification performed

| Check | Result |
|---|---|
| `./mvnw test` | 64 tests, 0 failures |
| App start with Docker Compose | Keycloak container healthy, realm imported, app started in ~24 s |
| Scripted sign-in with curl, both users | Themed login page → dashboard (200) with correct roles and decoded tokens |
| Role-based access | `/admin`: 403 for `daniel.hughes`, 200 for `olivia.bennett`; `/h2-console` 403 for standard users (test) |
| Single sign-out | Redirects to Keycloak's end-session endpoint; signing in again prompts for credentials |
| Signed-in user visits `/sign-in` | Redirected to the dashboard |
| Keycloak stopped, then *Sign in* | 503 "Identity service unavailable" page; normal redirect after restart |
| Visual review in headless Chrome at 1440 px and 390 px | Landing, Keycloak login, dashboard, ID token tab, 403, 404, signed-out banner, admin page, user menu |
| Browser console | No errors other than the expected 403 and 404 responses |

### 5.5 Not verified: suggested focus for the personal review

These items from the plan's verification list, or worth checking before a client sees the demo,
were **not** verified during development:

- **Self-registration end to end**: creating a new account through *Create an account* and
  landing on the dashboard with the `user` role. The realm configuration is in place but untested.
- **Keyboard-only navigation and screen reader behaviour**: tabs, user menu, demo panel and copy
  buttons were built for keyboard use but not tested by hand.
- **Formal WCAG AA contrast measurement**: colours were chosen for AA but not measured with a
  checker.
- **H2 console as an administrator**: access rules are tested, but connecting and querying through
  the browser was not exercised.
- **Themed Keycloak pages other than login**: registration, error, *page expired* and the account
  console link were not reviewed visually.
- **Browsers other than Chrome**, and real mobile devices (only emulated widths were checked).
- **Admin pagination with more than 20 events in the browser**: covered by a repository test, not
  viewed in the UI.
- **Session expiry**: silent re-login after the app session times out (30 minutes) was not
  exercised.
