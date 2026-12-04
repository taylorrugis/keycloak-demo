# Meridian Identity Portal — Keycloak authentication demo

A polished Spring Boot web application that demonstrates single sign-on with
[Keycloak](https://www.keycloak.org/), the open-source identity and access management platform,
using OpenID Connect.

Visitors land on a public page, sign in on a branded Keycloak login page, and arrive at a dashboard
showing who they are, their roles, their decoded tokens and their sign-in history. Administrators
also get an activity overview for every user. Every sign-in and sign-out is recorded in an H2
database.

"Meridian" is a fictional brand created for this demo.

This project was planned and built with [Claude Code](https://claude.com/claude-code). The planning
decisions, the approved plan and an implementation record are in
[`docs/development-plan.md`](docs/development-plan.md). Contributor and
AI-assistant guidelines are in [`CLAUDE.md`](CLAUDE.md).

---

## Contents

1. [What it demonstrates](#what-it-demonstrates)
2. [Prerequisites](#prerequisites)
3. [First-time setup](#first-time-setup)
4. [Running the demo](#running-the-demo)
5. [Using the application](#using-the-application)
6. [Stopping and resetting](#stopping-and-resetting)
7. [Configuration reference](#configuration-reference)
8. [Running the tests](#running-the-tests)
9. [Troubleshooting](#troubleshooting)
10. [How it works](#how-it-works)
11. [Project layout](#project-layout)
12. [Security notes](#security-notes)

---

## What it demonstrates

| Capability | Where to see it |
|---|---|
| OpenID Connect authorisation code flow with PKCE | *Sign in* from the landing page |
| Central, branded identity provider (Keycloak) | The "Meridian ID" login and registration pages |
| User profile from the ID token | Dashboard profile card |
| Decoded ID and access tokens | Dashboard → *ID token* / *Access token* tabs |
| Role-based access control (`user`, `admin`) | *Administration* page (admins only; others get a 403 page) |
| Audit trail stored in H2 | Dashboard *Recent activity*, admin activity table, H2 console |
| Single sign-out (RP-initiated logout) | User menu → *Sign out* ends the Keycloak session too |
| Self-registration | *Create an account* on the login page |
| Self-service account management | User menu → *Account settings* (Keycloak account console) |
| Graceful failure when the identity service is down | Stop Keycloak, then choose *Sign in* |

---

## Prerequisites

| Requirement | Version | Check with |
|---|---|---|
| Java JDK | 25 or newer | `java -version` |
| Docker Desktop (or Docker Engine with Compose v2) | Any recent version | `docker compose version` |
| Free ports | 8080 (app) and 8180 (Keycloak) | |
| Internet access | First run only, to download Maven dependencies and the Keycloak image (about 750 MB on disk) | |

You do **not** need Maven installed: the project includes the Maven wrapper (`mvnw` / `mvnw.cmd`).
You do not need Node.js either: there is no front-end build step.

---

## First-time setup

All commands run from the root of this repository (the folder containing `pom.xml`).

### 1. Start Docker

Open Docker Desktop and wait until it reports that the engine is running.

### 2. Create your `.env` file

The `.env` file holds the secrets shared by Keycloak and the application. It is gitignored, so each
machine needs its own copy.

**macOS / Linux / Git Bash**

```bash
cp .env.example .env
```

**Windows PowerShell**

```powershell
Copy-Item .env.example .env
```

### 3. Set the secrets

Open `.env` in any editor and replace the placeholder values:

```properties
KEYCLOAK_CLIENT_SECRET=<a long random value>
KEYCLOAK_ADMIN_USERNAME=admin
KEYCLOAK_ADMIN_PASSWORD=<a password for the Keycloak admin console>
DEMO_USER_PASSWORD=Meridian2026!
```

To generate a random client secret:

```bash
openssl rand -hex 24                                    # macOS / Linux / Git Bash
```

```powershell
$bytes = New-Object byte[] 24
[Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
($bytes | ForEach-Object { $_.ToString("x2") }) -join ""   # PowerShell
```

`DEMO_USER_PASSWORD` is the password for both seeded demo users. It is also shown on the landing
page's *Demo accounts* panel, so pick something you are happy to display.

> If you change any value in `.env` after Keycloak has been started once, run `docker compose down`
> so Keycloak re-imports the realm with the new values (see [Troubleshooting](#troubleshooting)).

---

## Running the demo

### From the command line

**macOS / Linux / Git Bash**

```bash
./mvnw spring-boot:run
```

**Windows PowerShell or Command Prompt**

```powershell
.\mvnw.cmd spring-boot:run
```

What happens:

1. Maven compiles the application (the first run downloads dependencies, which takes a few minutes).
2. Spring Boot's Docker Compose support runs `docker compose up` for `compose.yaml`, starting
   Keycloak and importing the `demo` realm, demo users and login theme.
3. The application waits until Keycloak reports healthy (about 20–30 seconds on first start).
4. The log shows `Started KeycloakDemoApplication`. The demo is ready.

Open **<http://localhost:8080>**.

### From IntelliJ IDEA

1. Open the repository root and let IntelliJ import the Maven project.
2. Run `KeycloakDemoApplication` (`src/main/java/com/tr/keycloakdemo/KeycloakDemoApplication.java`).
3. Make sure the run configuration's **working directory is the repository root** (the default). The app
   reads `.env`, `compose.yaml` and stores its database in `./data` relative to that folder.

### Useful URLs

| URL | What | Credentials |
|---|---|---|
| <http://localhost:8080> | Meridian Identity Portal | Demo accounts below |
| <http://localhost:8180/admin> | Keycloak admin console | `KEYCLOAK_ADMIN_USERNAME` / `KEYCLOAK_ADMIN_PASSWORD` from `.env` |
| <http://localhost:8180/realms/demo/account> | Keycloak self-service account console | Any demo account |
| <http://localhost:8080/h2-console> | Audit database console (admins only) | See [Inspecting the database](#inspecting-the-audit-database) |

### Demo accounts

| Username | Name | Roles | Password |
|---|---|---|---|
| `olivia.bennett` | Olivia Bennett | `admin`, `user` | `DEMO_USER_PASSWORD` from `.env` |
| `daniel.hughes` | Daniel Hughes | `user` | `DEMO_USER_PASSWORD` from `.env` |

You can sign in with either the username or the email address
(`olivia.bennett@meridian.example`, `daniel.hughes@meridian.example`).

---

## Using the application

A step-by-step presenter talk track is in
[`docs/demo-script.md`](docs/demo-script.md). In summary:

### Landing page (public)

- Explains the product, its capabilities and the three-step sign-in flow.
- The *Demo accounts* panel in the bottom-right corner lists the demo users and their password, with
  a copy button. Close it with **×**; it stays hidden until the browser tab is closed.
- Once signed in, the main button changes to **Go to your dashboard**.

### Signing in

1. Choose **Sign in** (top right) or **Sign in with Meridian ID**.
2. The browser moves to Keycloak at `localhost:8180`, the central identity service. The application
   never sees the password.
3. Enter a demo username and password and choose **Sign in**.
4. Keycloak redirects back to the portal's dashboard.

New visitors can choose **Create an account** on the login page. New accounts get the `user` role
and appear in the audit trail like any other user.

### Dashboard

| Section | Shows |
|---|---|
| Profile card | Name, username, email with verified badge, roles, Keycloak user ID |
| Previous sign-in | When you last signed in before this session |
| Total sign-ins | How many sign-ins this portal has recorded for you |
| Session started | When Keycloak authenticated you (`auth_time`) |
| *Recent activity* tab | Your last 10 sign-ins and sign-outs, with device and IP address |
| *ID token* tab | Every claim in your ID token with friendly labels, plus the encoded token and JSON |
| *Access token* tab | The same for the access token used to call protected services |

Hover over a relative time such as "3 minutes ago" to see the exact date and time.

### Administration (admins only)

Sign in as `olivia.bennett` to see **Administration** in the navigation.

- Totals for unique users, sign-ins today and sign-ins in the last seven days.
- Every user's sign-in activity, newest first, filterable by user and event type, 20 per page.
- **Keycloak admin console** and **Audit database** shortcuts.

Standard users such as `daniel.hughes` who open `/admin` get a branded *Access restricted* page.

### Account settings and signing out

Open the user menu (your initials, top right):

- **Account settings** opens Keycloak's account console in a new tab, where you can change your
  password or name and see active sessions.
- **Sign out** records a sign-out event, ends your session in both the portal and Keycloak, and
  returns you to the landing page with a confirmation banner. Signing in again asks for your password.

### Inspecting the audit database

1. Sign in as `olivia.bennett` and choose **Administration → Audit database** (or open
   <http://localhost:8080/h2-console>).
2. Enter these connection details:

   | Field | Value |
   |---|---|
   | JDBC URL | `jdbc:h2:file:./data/meridian` |
   | User Name | `sa` |
   | Password | *(leave empty)* |

3. Choose **Connect** and run, for example:

   ```sql
   SELECT * FROM LOGIN_EVENT ORDER BY OCCURRED_AT DESC;
   ```

### Managing users and roles in Keycloak

1. Open <http://localhost:8180/admin> and sign in with the admin credentials from `.env`.
2. Switch to the **demo** realm (realm selector, top left).
3. Under **Users** you can create users, set passwords (*Credentials* tab) and assign roles
   (*Role mapping* → *Assign role* → `admin`).
4. Role changes take effect the next time that user signs in to the portal.

---

## Stopping and resetting

| Task | Command (from the repository root) |
|---|---|
| Stop the application | `Ctrl+C` in the terminal, or stop it in IntelliJ |
| Stop Keycloak | `docker compose stop` |
| Stop and remove Keycloak (resets users, roles and sessions to the realm file) | `docker compose down` |
| Clear the sign-in history | Stop the app, then delete the `data` folder (`rm -rf data` or `Remove-Item -Recurse data`) |

Keycloak deliberately keeps running when the application stops, so restarting the app during
development is quick. Run `docker compose down` when you have finished.

**Before a client demo**, reset everything for a clean history:

```bash
docker compose down
rm -rf data
./mvnw spring-boot:run
```

---

## Configuration reference

Application settings live in `src/main/resources/application.properties`. Secrets come
from `.env`, which both Docker Compose and Spring Boot read.

### `.env` variables

| Variable | Used by | Purpose |
|---|---|---|
| `KEYCLOAK_CLIENT_SECRET` | Keycloak and app | Shared secret of the `keycloak-demo-app` client |
| `KEYCLOAK_ADMIN_USERNAME` | Keycloak | Admin console username |
| `KEYCLOAK_ADMIN_PASSWORD` | Keycloak | Admin console password |
| `DEMO_USER_PASSWORD` | Keycloak and app | Password of the seeded demo users; shown on the landing page |

### Application properties

| Property | Default | Purpose |
|---|---|---|
| `meridian.keycloak.base-url` | `http://localhost:8180` | Keycloak URL, used by both the browser and the server |
| `meridian.keycloak.realm` | `demo` | Keycloak realm |
| `meridian.keycloak.client-id` | `keycloak-demo-app` | OpenID Connect client |
| `meridian.keycloak.client-secret` | `${KEYCLOAK_CLIENT_SECRET}` | Must match the secret Keycloak imported |
| `meridian.time-zone` | `Europe/London` | Time zone for all displayed dates and times |
| `meridian.demo.show-credentials` | `true` | Show the *Demo accounts* panel on the landing page |
| `meridian.demo.accounts[n].*` | Olivia and Daniel | Accounts listed in that panel |
| `spring.datasource.url` | `jdbc:h2:file:./data/meridian` | Audit database location |
| `server.port` | `8080` | Application port |

If you change the application port, also update the redirect URIs in
`keycloak/realm/demo-realm.json` (`redirectUris`, `webOrigins`, `rootUrl`,
`post.logout.redirect.uris`), then run `docker compose down` so Keycloak re-imports the realm.

### Keycloak realm and theme

- `keycloak/realm/demo-realm.json` defines the realm, client, roles, demo users and token settings.
  It is imported when the Keycloak container is created.
- `keycloak/themes/meridian/login/` holds the login theme (CSS, logo and UK English copy).
  Keycloak runs in development mode, so theme changes show up on the next page refresh.

---

## Running the tests

```bash
./mvnw test           # macOS / Linux / Git Bash
.\mvnw.cmd test       # Windows
```

Keycloak and Docker are **not** needed for the tests. They cover:

- unit tests for time formatting, user-agent descriptions, token decoding and role mapping
- audit queries against an in-memory H2 database
- MVC slice tests, using Spring Security's mocked OpenID Connect login, for access rules, sign-in,
  sign-out, CSRF protection and input validation

---

## Troubleshooting

| Symptom | Cause and fix |
|---|---|
| `Could not resolve placeholder 'KEYCLOAK_CLIENT_SECRET'` on startup | `.env` is missing, or the app is not running from the repository root. Create `.env` ([setup](#first-time-setup)) and check the working directory. |
| `docker compose up failed` or `Cannot connect to the Docker daemon` | Docker is not running. Start Docker Desktop and try again. |
| `Set KEYCLOAK_ADMIN_USERNAME in .env` (or similar) from Docker Compose | A variable is missing from `.env`. Compare it with `.env.example`. |
| `Port 8080 was already in use` | Another program is using the port. Stop it, or set `server.port` (see [configuration](#application-properties)). |
| Keycloak fails to start because port 8180 is in use | Stop the other program, or change the host port in `compose.yaml` and `meridian.keycloak.base-url`. |
| Sign-in returns *We couldn't complete your sign-in*, and the log mentions `invalid_client` | The client secret in `.env` differs from the one Keycloak imported, usually because `.env` changed after the first start. Run `docker compose down`, then start the app again. |
| Demo password is rejected | Same cause: Keycloak still holds the old `DEMO_USER_PASSWORD`. Run `docker compose down` and restart. |
| *Identity service unavailable* page | The app cannot reach Keycloak. Check `docker compose ps` shows it as `healthy`; if it is still starting, wait a few seconds and choose *Try again*. |
| Keycloak shows *Invalid parameter: redirect_uri* | The app is not on `http://localhost:8080`. Use that URL (not `127.0.0.1`), or update the realm file as described in [configuration](#application-properties). |
| Login page shows Keycloak's default look | The theme folder is not mounted. Run `docker compose down` and start from the repository root so the relative paths in `compose.yaml` resolve. |
| Old sign-in history appears | History is kept in `./data`. Stop the app and delete the folder to start fresh. |

To see Keycloak's own logs:

```bash
docker compose logs -f keycloak
```

---

## How it works

```
 Browser
   │  1. GET /dashboard (not signed in)
   ▼
 Spring Boot app :8080 ──2. redirect──▶ Keycloak :8180 (realm "demo", theme "meridian")
   ▲                                       │  3. user signs in (password never reaches the app)
   └──────4. redirect with code ◀──────────┘
      5. app exchanges the code for ID + access tokens (server-to-server, client secret + PKCE)
      6. sign-in recorded in H2 (./data/meridian); session cookie issued
```

- **Back end:** Spring Boot 4.2 (Java 25), Spring Security OAuth2 Client, Spring Data JPA, H2.
- **Front end:** server-rendered Thymeleaf pages with a hand-written design system
  (`static/css/meridian.css`) and a small, optional JavaScript file for tabs, copy buttons and menus.
  Tokens stay on the server, except where the token inspector deliberately displays them.
- **Identity:** Keycloak 26.8 in Docker, configured entirely from files in `keycloak/`.
- **Roles:** a protocol mapper adds the user's realm roles to the ID token's `roles` claim; the app
  maps them to Spring Security authorities (`ROLE_ADMIN`, `ROLE_USER`).
- **Sign-out:** the app records the event, clears its session and redirects to Keycloak's
  end-session endpoint, which ends the single sign-on session and returns to `/?signedOut`.
- **Resilience:** the Keycloak client is configured explicitly rather than through OIDC discovery,
  so the app starts even when Keycloak is down. *Sign in* checks Keycloak first and shows a friendly
  page if it cannot be reached.

---

## Project layout

```
.env.example                      Template for local secrets (copy to .env)
compose.yaml                      Keycloak service definition
keycloak/realm/demo-realm.json    Realm, client, roles and demo users
keycloak/themes/meridian/login/   Branded login theme
docs/demo-script.md               Presenter talk track
docs/development-plan.md          Planning decisions, approved plan and build record
src/main/java/com/tr/keycloakdemo/
  config/    Security, Keycloak client registration, role mapping, properties
  audit/     Sign-in/sign-out recording and queries
  token/     JWT decoding for the token inspector
  web/       Controllers and view models
  support/   Time formatting, user-agent and IP helpers
src/main/resources/
  application.properties
  templates/ Thymeleaf pages, fragments and error pages
  static/    CSS, JavaScript, logo and the Inter font
src/test/                         Unit and MVC tests
CLAUDE.md                         Guidance for Claude Code and contributors
README.md                         This guide
```

---

## Security notes

This project is built for local demonstrations:

- Keycloak runs in **development mode over plain HTTP** with an in-container database.
- The **H2 console** is enabled for administrators and allows arbitrary SQL on the audit database.
- Demo passwords are displayed on the landing page.

Do not expose it to a network as-is. For a real deployment, run Keycloak in production mode behind
HTTPS with a proper database, disable the H2 console, hide the demo credentials and manage secrets
with a secrets manager.

The Inter typeface is bundled under the SIL Open Font License.
