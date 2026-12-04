# Presenter script — Meridian Identity Portal

A 10–15 minute walkthrough. Timings are approximate; the *Say* lines are suggestions, not a script
to read word for word.

## Before the meeting

1. Start Docker Desktop, then run `./mvnw spring-boot:run` from the repository root.
2. For a clean history: stop the app, run `docker compose down` and `rm -rf data`, then start again.
3. Open <http://localhost:8080> in a fresh browser window (or a private window), at 100% zoom.
4. Open a second tab with the Keycloak admin console (<http://localhost:8180/admin>) and sign in
   with the admin credentials from `.env`. Keep it in the background.
5. Optional rehearsal: sign in once as each demo user so the dashboards have some history, then
   sign out.

## 1. The problem (1 min) — landing page

*Show:* the landing page hero and the four capability cards.

*Say:* "Most organisations have dozens of applications, each with its own login. Meridian puts one
trusted identity service in front of all of them: people sign in once, access is driven by roles,
and every sign-in is audited."

Scroll to **How it works** and walk through the three steps.

## 2. Signing in (2 min) — the Keycloak login page

*Do:* click **Sign in with Meridian ID**.

*Point out:*
- The address bar has changed to `localhost:8180`: this is the identity service, not the
  application. "The portal never sees the password."
- The page is branded to match. "Keycloak is open source and fully themeable."
- *Create an account* — self-registration is a realm setting, not application code.

*Do:* sign in as `daniel.hughes` (password from the demo accounts panel).

## 3. Who am I? (3 min) — the dashboard

*Point out:*
- Profile card: name, verified email and roles all come from the signed ID token.
- **Previous sign-in / Total sign-ins**: recorded by the application in its own database.
- **Session started**: the `auth_time` Keycloak reports.

*Do:* open the **ID token** tab.

*Say:* "This is exactly what the identity service told the application about Daniel. It's signed,
so the application can trust it without a database lookup. Note `roles` — that's what drives
access control."

*Do:* expand **Encoded token and JSON** to show the three coloured parts of the JWT, then open the
**Access token** tab. "The access token is what the portal would present to other services on
Daniel's behalf. It lasts five minutes and renews automatically."

## 4. Role-based access (1 min)

*Do:* go to <http://localhost:8080/admin>.

*Say:* "Daniel is a standard user, so he's turned away. The rule lives in one line of security
configuration; the role itself is managed centrally in Keycloak."

## 5. Single sign-out (1 min)

*Do:* user menu → **Sign out**.

*Point out:* the "signed out securely" banner. Click **Sign in** again: Keycloak asks for a
password, proving the central session ended too, not just the application's.

## 6. The administrator's view (3 min)

*Do:* sign in as `olivia.bennett`.

*Point out:* the **Administration** link appears in the navigation for Olivia only.

*Do:* open **Administration**.
- Stat tiles and the full activity log, including Daniel's sign-in and sign-out from a few
  minutes ago, with device and IP.
- Filter by user `daniel.hughes`, then by event *Signed out*.
- **Audit database** opens the H2 console: `SELECT * FROM LOGIN_EVENT ORDER BY OCCURRED_AT DESC;`
  shows the raw records.

## 7. Central control (2 min) — optional

*Do:* switch to the Keycloak admin console tab → realm **demo** → *Users* → `daniel.hughes` →
*Role mapping* → assign **admin**.

*Do:* back in the portal, sign out, then sign in as Daniel: the Administration page is now
available. "No code change, no deployment — access is managed in one place."

Remember to remove the role again afterwards, or run `docker compose down` to reset.

## Likely questions

- **Where are passwords stored?** Only in Keycloak, hashed. The application never receives them.
- **Can it use our existing directory?** Yes. Keycloak can federate users from LDAP or Active
  Directory, and broker logins to Microsoft Entra ID, Google and other SAML or OIDC providers.
- **MFA?** Keycloak supports one-time passwords, WebAuthn and passkeys through configuration of
  the authentication flow.
- **What if Keycloak is down?** Users already signed in keep working until their session needs
  renewing; new sign-ins see a clear "identity service unavailable" page. (Demonstrate with
  `docker compose stop keycloak` if asked, then `docker compose start keycloak`.)
