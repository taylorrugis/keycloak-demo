# Security review — Meridian Identity Portal

| | |
|---|---|
| **Date** | 5 December 2026 |
| **Scope** | Entire repository, uncommitted working tree (all application code, configuration, Keycloak realm and theme, templates, static assets). Excludes `.git/`, `target/`, `.idea/` and the local `.env`. |
| **Method** | Claude Code `security-review` skill: (1) identification pass across every file; (2) an independent false-positive check of each candidate finding; (3) only findings with confidence of 8/10 or higher are reported |
| **Result** | **No vulnerabilities reported.** 38 checks: 28 PASS, 0 FAIL, 10 N/A. One candidate finding was raised and then rejected by the false-positive check (confidence 2/10). |

---

## 1. Summary

The review found no high-confidence vulnerabilities. The security controls the design relies on are
present and correctly wired:

- **Output encoding:** every dynamic value in the Thymeleaf templates is rendered with `th:text`
  or `th:href`. There is no `th:utext`, no inline script, and `app.js` uses only `textContent` and
  DOM construction.
- **Authentication:** OpenID Connect authorisation code flow with PKCE (S256), issuer validation
  and JWKS signature verification, all handled by Spring Security.
- **Authorisation:** authorities come only from the signed ID token's `roles` claim. That claim is
  produced by a Keycloak realm-role mapper that self-registered users cannot influence. `/admin/**`
  and `/h2-console/**` require `ROLE_ADMIN`; everything else that isn't public requires
  authentication.
- **Injection:** the admin search uses Criteria API predicates (bound parameters). No query is built
  from strings.
- **CSRF and session:** CSRF protection is on, sign-out is a CSRF-protected `POST`, the session ID
  changes at login, and single sign-out ends the Keycloak session.
- **Secrets:** no secrets are committed. The client secret and passwords are environment
  placeholders.
- **Error handling:** no stack traces or exception messages reach the browser.

---

## 2. Candidate findings and false-positive check

| # | Candidate | Raised as | False-positive check | Outcome |
|---|---|---|---|---|
| 1 | Admin demo password shown to unauthenticated visitors on the landing page (`application.properties:12`, `LandingController.java:27-34`, `index.html:165`) | Medium, 0.8 | **2/10: false positive** | Not reported |

**Why candidate 1 was rejected:**

- **It's intended behaviour.** The demo-credentials panel was an explicit requirement in the
  approved plan, so the presenter never has to remember the logins. The code default is off
  (`MeridianProperties`, `@DefaultValue("false")`); the demo configuration turns it on.
- **The password isn't a secret.** It is a seeded demo password supplied by the operator through
  `DEMO_USER_PASSWORD`.
- **The claimed network attack path fails.** The Keycloak client accepts only
  `http://localhost:8080/login/oauth2/code/keycloak` as a redirect URI (`demo-realm.json:69`), and
  the app sends browsers to Keycloak at `http://localhost:8180` (`application.properties:8`). A
  visitor from another machine therefore cannot complete sign-in or reach `/admin`.
- **What remains is hardening advice** (bind to loopback, default the panel off), which the review
  rules exclude.

See section 5 for optional hardening if the demo will ever run on a shared network.

---

## 3. Checklist

| # | Category | Check | Result | Evidence |
|---|---|---|---|---|
| 1 | Input validation | SQL injection | PASS | `LoginAuditService.java:132-143` filters with `criteria.equal(...)` (bound parameters). Repository `@Query`s (`LoginEventRepository.java:28,32`) take no input. |
| 2 | Input validation | Command injection | N/A | No `ProcessBuilder` or `Runtime.exec`. The Compose healthcheck is static. |
| 3 | Input validation | XXE | N/A | No XML parsing of untrusted input. |
| 4 | Input validation | Server-side template injection | PASS | Controllers return constant view names. The icon fragment switches only on constant names. |
| 5 | Input validation | NoSQL injection | N/A | No NoSQL store. |
| 6 | Input validation | Path traversal | N/A | No file operations on user input. Static files are served by Spring's resource handler. |
| 7 | Authentication | Authentication bypass | PASS | `SecurityConfig.java:89-92`: explicit public paths, then admin paths, then `anyRequest().authenticated()`. |
| 8 | Authorisation | Privilege escalation via self-registration | PASS | `roles` comes from the realm-role mapper (`demo-realm.json:77-92`). New users get only `user` via `default-roles-demo`. `KeycloakAuthoritiesMapper` reads only the signed, issuer-validated ID token. |
| 9 | Authorisation | Privilege escalation via advertised demo credentials | PASS (by design) | The panel is an intended demo feature. A remote sign-in is blocked by the localhost-only redirect URI (`demo-realm.json:69`). See section 2. |
| 10 | Authentication | Session management (fixation, timeout, logout) | PASS | Session ID changes at login (Spring Security default). Sign-out is a CSRF-protected `POST` with single sign-out (`SecurityConfig.java:83-86,98-100`). 30-minute timeout. |
| 11 | Authentication | JWT handling | PASS | Signatures are verified by Spring's ID token decoder against the realm JWKS (`SecurityConfig.java:66`). `TokenInspectorService` only decodes for display and is never used for decisions. |
| 12 | Authorisation | Authorisation bypass / IDOR | PASS | `hasRole("ADMIN")` on `/admin/**` and `/h2-console/**`. The dashboard queries only the caller's own subject (`DashboardController.java:47-53`). |
| 13 | Authentication | CSRF | PASS | On by default. Exempt only for the admin-only, loopback-only `/h2-console/**` (`SecurityConfig.java:102`). Forms use `th:action`, which adds the token. |
| 14 | Authentication | Open redirect | PASS | Saved requests are created by the app only. `post_logout_redirect_uri` is fixed (`SecurityConfig.java:38-39`). Keycloak redirect URIs are exact or limited to the app's origin (`demo-realm.json:69,72`). |
| 15 | Authentication | PKCE | PASS | `requireProofKey(true)` (`SecurityConfig.java:70`) and `pkce.code.challenge.method: S256` (`demo-realm.json:73`). |
| 16 | Authentication | Issuer validation (hand-built client registration) | PASS | `.issuerUri(...)` (`SecurityConfig.java:63`) enables the `iss` check. Endpoints come from configuration. |
| 17 | Secrets | Hardcoded secrets in committed files | PASS | `${...}` placeholders in `application.properties:11,13`, `demo-realm.json:62,107,123` and `compose.yaml:10-14`. Test values are dummies. |
| 18 | Cryptography | Weak algorithms | N/A | No application-level cryptography. Keycloak signs with RS256. |
| 19 | Cryptography | Key storage and management | N/A | Signing keys stay inside Keycloak. |
| 20 | Cryptography | Randomness | N/A | State, nonce and PKCE values are generated by Spring Security. |
| 21 | Cryptography | Certificate validation bypass | PASS | No custom `TrustManager` or `HostnameVerifier`. `IdentityProviderStatus` uses the default `HttpClient`. |
| 22 | Code execution | Unsafe deserialisation | PASS | Jackson reads only into `Map<String,Object>`, with no default typing (`TokenInspectorService.java:27,105`). |
| 23 | Code execution | YAML deserialisation | N/A | No YAML parsing at runtime. |
| 24 | Code execution | Eval / dynamic code | PASS | No `eval`, `Function` or `innerHTML` in `app.js`. |
| 25 | XSS | Reflected (`user`/`type` params, URLs) | PASS | `type` binds to an enum. `user` is rendered with `th:value`/`th:text`. Pagination URLs use a fixed path with `UriComponentsBuilder.encode()` and an escaped `th:href` (`AdminController.java:65-74`). |
| 26 | XSS | Stored (self-registered names, email, username, user agent) | PASS | All rendered with `th:text` (`admin.html:98-107`, `dashboard.html`, `layout.html`, `token.html`). |
| 27 | XSS | DOM-based | PASS | `app.js` uses `textContent`, `createElement` and `replaceChildren` only (`app.js:55,87-99`). |
| 28 | XSS | Keycloak `displayNameHtml` / theme messages | PASS | Static, admin-controlled values (`demo-realm.json:5`, `messages_en.properties`). |
| 29 | Data exposure | Sensitive data in logs | PASS | Logs record only Keycloak subject IDs and exception messages, never tokens, passwords or emails. |
| 30 | Data exposure | PII handling | PASS | Email and IP are visible only to the user themselves and to `ROLE_ADMIN`. |
| 31 | Data exposure | Endpoint data leakage | PASS (by design) | The demo password on `/` is the intended demo feature (see #9 and section 2). No other public endpoint exposes data. |
| 32 | Data exposure | Debug information / error pages | PASS | `include-stacktrace=never`, `include-message=never`, whitelabel off (`application.properties:34-36`). Error templates render constant text plus the status code. |
| 33 | Configuration | H2 console | PASS (accepted for local demo) | `ROLE_ADMIN` only, and `web-allow-others=false` rejects non-loopback clients (`application.properties:26`). |
| 34 | Configuration | SSRF | PASS | `IdentityProviderStatus` builds its URL only from `meridian.keycloak.*` configuration. |
| 35 | Configuration | Client IP header trust | PASS | `ClientIpResolver` uses `getRemoteAddr()` only and never reads `X-Forwarded-For`. |
| 36 | Configuration | Clickjacking / frame options | PASS | `frameOptions().sameOrigin()` (`SecurityConfig.java:103`). |
| 37 | Configuration | Keycloak realm settings | PASS (accepted for local demo) | Brute-force protection on, `sslRequired: external`, no direct-access or implicit grants, confidential client. Self-registration grants only `user`. |
| 38 | Configuration | Docker Compose exposure | PASS (accepted for local demo) | Dev mode on port 8180. Bootstrap admin credentials must be supplied from `.env` (`:?` guards in `compose.yaml:10-11`). |

---

## 4. Observations below the reporting threshold

These are not vulnerabilities under the review's rules, but they are worth knowing about:

| Observation | Assessment |
|---|---|
| An administrator using the H2 console from the host machine can run arbitrary SQL and JDBC URLs (e.g. `CREATE ALIAS`), which amounts to code execution as the app's user. The datasource has no password. | Accepted for a local demo: admin-only and loopback-only. Disable the console outside development (see section 5). |
| The session cookie has no `Secure` flag, and Keycloak runs in dev mode over HTTP. | Expected for `localhost`. Needs HTTPS and production mode for any real deployment. |
| `verifyEmail: false` lets self-registered users claim any unused email address. | Email is never used for authorisation; the only effect is confusing entries in the admin view. |
| `rememberMe: true` with a 10-hour maximum SSO session. | Acceptable for a demo. |
| The demo password suggested in `.env.example` and `README.md` is a known value. | Operators should choose their own in `.env`. |
| The app listens on all interfaces, and Keycloak is published on all interfaces. | Remote sign-in is blocked by the localhost redirect URI, but binding to loopback is simple defence in depth (see section 5). |
| *Raised in review, corrected:* "`AdminController` lacks `@Validated`, so `@Min`/`@Size` are not enforced and `page=-1` causes a 500." | **Incorrect.** Spring Framework 6.1+ applies built-in method validation to constrained `@RequestParam`s without `@Validated`. `WebSecurityTest.adminPageRejectsNegativePage` and `adminPageRejectsUnknownEventType` confirm both return **400**. |

---

## 5. Optional hardening (not required by this review)

Consider these before running the demo anywhere other than a personal machine:

1. **Bind to loopback:** set `server.address=127.0.0.1`, and publish Keycloak as
   `"127.0.0.1:8180:8080"` in `compose.yaml`.
2. **Use a profile for the demo panel:** set `meridian.demo.show-credentials=true` only in a
   `demo` profile, or show only the standard user's credentials.
3. **Disable the H2 console outside development:** set `spring.h2.console.enabled=false` in
   non-dev profiles.
4. **For any real deployment:** run Keycloak in production mode behind HTTPS with a real database,
   add the `Secure` cookie flag, and turn on email verification.

---

## 6. How this review was performed

1. **Identification:** one reviewer pass over every source, configuration, template, realm and
   theme file. It traced attacker-controlled data (request parameters, self-registered profile
   fields, user agents, token claims) to every sink.
2. **False-positive filtering:** each candidate was re-checked independently against the code,
   using the skill's exclusion rules and precedents. It was scored from 1 to 10.
3. **Threshold:** only candidates scoring 8 or higher would be reported as vulnerabilities. None
   qualified.

Supporting evidence from the automated test suite (64 tests, all passing):
- access rules: anonymous users redirected to sign-in; `/admin` and `/h2-console` forbidden for
  standard users
- CSRF required for sign-out
- validation of admin query parameters (400 for bad input)
- PKCE on the authorisation request
- single sign-out redirect
