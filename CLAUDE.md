# CLAUDE.md

Guidance for Claude Code (and human contributors) working in this repository.

## Project overview

**Meridian Identity Portal** is a client-demo web application showing OpenID Connect
authentication with Keycloak. "Meridian" is a fictional brand. The demo must look polished and read
professionally: treat UI copy and visual quality as requirements, not extras.

- Full setup and usage: `README.md`
- Original plan and decision log: `docs/development-plan.md`
- Presenter talk track: `docs/demo-script.md`

The Maven project is at the repository root. Run all commands from there.

## Tech stack

| Area | Technology |
|---|---|
| Language | Java 25 |
| Framework | Spring Boot 4.2 (Spring Framework 7, Spring Security 7) |
| Build | Maven via the wrapper (`./mvnw`, `mvnw.cmd`) |
| Web | Spring MVC + Thymeleaf (server-rendered), `thymeleaf-extras-springsecurity6` |
| Auth | Spring Security OAuth2 Client (`oauth2Login`), Keycloak 26.8 as the OpenID Provider |
| Data | Spring Data JPA, Hibernate 7, H2 (file-based, `./data`) |
| JSON | Jackson 3 (`tools.jackson.*` packages, not `com.fasterxml.jackson.*`) |
| Infra | Docker Compose, started by `spring-boot-docker-compose` |
| Tests | JUnit 5, AssertJ, Mockito, Spring Security Test, `@WebMvcTest`, `@DataJpaTest` |
| Front end | Hand-written CSS design system and vanilla JavaScript. No Node build. |

## Commands

```bash
./mvnw spring-boot:run     # run the app; starts Keycloak through Docker Compose
./mvnw test                # all tests; no Docker or Keycloak needed
./mvnw -q compile          # quick compile check
docker compose down        # stop Keycloak and reset it to the realm file
docker compose logs -f keycloak
```

Local secrets live in `.env` (gitignored; template `.env.example`). Never commit
`.env`, never print its values, and never hardcode secrets in code or config.

## Architecture

```
config/   SecurityConfig (filter chain + ClientRegistrationRepository), KeycloakAuthoritiesMapper,
          MeridianProperties (@ConfigurationProperties "meridian.*"), MeridianConfig (Clock bean)
audit/    LoginEvent entity, repository, LoginAuditService, success and logout handlers
token/    TokenInspectorService: decodes JWTs for display only (no signature verification)
web/      Controllers, view-model records (UserProfileView, ActivityRow), IdentityProviderStatus
support/  RelativeTimeFormatter, UserAgentDescriber, ClientIpResolver, DisplayTime
```

Key design decisions. Keep these unless the user asks otherwise:

- **The Keycloak client is registered in code** (`SecurityConfig#clientRegistrationRepository`),
  not with `issuer-uri`, so the app starts while Keycloak is down. The end-session endpoint is
  supplied as provider metadata so `OidcClientInitiatedLogoutSuccessHandler` performs single sign-out.
- **PKCE is required** (`requireProofKey(true)`), and the realm client enforces S256.
- **Roles** come from the ID token's `roles` claim (a realm protocol mapper) and are mapped to
  `ROLE_*` authorities by `KeycloakAuthoritiesMapper`.
- **Sign-in starts at `/sign-in`**, which checks Keycloak is reachable before redirecting to
  `/oauth2/authorization/keycloak`. A browser redirect to a dead Keycloak cannot be caught later.
- **Auditing** happens in `LoginAuditSuccessHandler` and `AuditLogoutHandler`. Audit write failures
  are logged and never block sign-in or sign-out.
- **Services stay web-agnostic.** Controllers and handlers translate `HttpServletRequest` into
  records such as `ClientDetails` before calling services.
- **Time** always comes from the injected `Clock` (zone `meridian.time-zone`), never `Instant.now()`.

## Coding conventions

Match the existing code. In particular:

- 2-space indentation, no tabs; lines under 100 characters; one blank line between methods.
- `final` for locals by default; early returns over nesting; methods under ~40 lines.
- Descriptive names: verbs for methods (`findPreviousSignIn`), questions for booleans
  (`isAvailable`), `UPPER_SNAKE_CASE` constants. No magic numbers or strings.
- Imports: static imports first (tests), then `java.*`, then a blank line and all other imports
  in alphabetical order (`com.tr.*`, `jakarta.*`, `lombok.*`, `org.*`, `tools.*`). This matches
  the existing files. No wildcard imports (except static test helpers) and no unused imports.
- Javadoc on every public class, record and public method; comments explain *why*, not *what*.
- No `System.out.println`, commented-out code or TODOs without context.
- Lombok is limited to `@RequiredArgsConstructor`, `@Slf4j`, `@Getter`, `@Builder` and
  `@NoArgsConstructor`. Prefer records for immutable data and view models.
- UI copy is **UK English** (organisation, authorise, centralised), uses a professional tone and
  typographic apostrophes (’).

## Java and Spring Boot best practices

- **Constructor injection only.** No field `@Autowired` in main code. Keep dependencies `final`.
- **Configuration** belongs in type-safe `@ConfigurationProperties` records with `@Validated`
  constraints, not scattered `@Value` annotations. Add new settings under `meridian.*`.
- **Boot 4 modular starters:** use the new artifact names (`spring-boot-starter-webmvc`,
  `spring-boot-starter-security-oauth2-client`, and `*-test` starters such as
  `spring-boot-starter-webmvc-test`). Slice-test annotations moved packages, e.g.
  `org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest` and
  `org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest`.
- **Dependencies:** let the Boot BOM manage versions. Ask before adding any new dependency, and
  prefer the JDK or an existing dependency.
- **Transactions:** service classes default to `@Transactional(readOnly = true)` and mark writes
  `@Transactional`. `spring.jpa.open-in-view` stays `false`.
- **Persistence:** use derived queries, JPQL with parameters, or `Specification`s. Never build
  query strings by concatenation. Entities have a protected no-args constructor and no public setters.
- **Validation:** validate at the boundary (`@RequestParam` constraints such as `@Min` and `@Size`,
  enum binding). Invalid input should produce a 400, never a 500.
- **Exceptions:** throw specific types (e.g. `InvalidTokenFormatException`). Catch only what you
  can handle, and log with context but without tokens, passwords or personal data. Log the Keycloak
  subject ID, not usernames or emails.
- **Thread interruption:** when catching `InterruptedException`, restore the flag
  (`Thread.currentThread().interrupt()`).

## Spring Security and OAuth2

- Keep every access rule in `SecurityConfig`. Public paths are listed explicitly; `/admin/**` and
  `/h2-console/**` require `ROLE_ADMIN`; everything else requires authentication.
- CSRF stays on. It is ignored only for `/h2-console/**`. Sign-out is a `POST` with the CSRF token
  (Thymeleaf `th:action` adds it automatically).
- Never show or log the refresh token. The token inspector displays ID and access tokens by design.
- If you add a page, decide explicitly whether it is public, authenticated or admin-only, and add a
  `WebSecurityTest` case for it.

## Keycloak

- The realm is defined entirely in `keycloak/realm/demo-realm.json`. It is imported only when the
  container is created, so run `docker compose down` after editing it or changing `.env`.
- `${ENV_VAR}` placeholders in the realm file are substituted by Keycloak from the container's
  environment (see `compose.yaml`).
- If you define realm roles, you must also declare the built-in `offline_access` and
  `uma_authorization` roles, or the import fails.
- The login theme (`keycloak/themes/meridian/login`) extends the classic `keycloak` theme using CSS
  and message overrides only. Avoid FreeMarker template overrides; they break on Keycloak upgrades.
  The realm's `displayNameHtml` passes through Keycloak's HTML sanitiser, so keep its markup simple.
- Keep the image tag pinned in `compose.yaml`. When upgrading, re-run the full verification below.

## Thymeleaf and front end

- Layout pieces live in `templates/fragments/` (`layout.html`, `icons.html`, `token.html`).
  Reuse them instead of copying markup.
- `th:replace` swaps the whole element, so attributes such as `class` on the placeholder are lost.
  Style icons through their parent element.
- Single quotes inside Thymeleaf string literals end the literal. Use typographic apostrophes (’)
  in copy.
- Always use `th:text` (escaped), never `th:utext`, for data.
- CSS design tokens live at the top of `static/css/meridian.css` and are mirrored in
  `keycloak/themes/meridian/login/resources/css/meridian-login.css`. Change both together.
- Grid children holding long content need `min-width: 0` to avoid horizontal overflow on mobile.
- JavaScript (`static/js/app.js`) is progressive enhancement only: every page must work without it.
  No inline scripts and no third-party CDNs. The demo must work offline, which is why the Inter
  font is self-hosted.
- Accessibility: semantic landmarks, visible focus rings, AA contrast, ARIA tabs with keyboard
  support, `aria-hidden` on decorative SVGs.

## Testing

- Every new behaviour gets a test. Test names describe behaviour
  (`signOutRecordsEventAndEndsKeycloakSession`).
- Web and security behaviour belongs in `WebSecurityTest` (`@WebMvcTest` with the security beans
  imported). Use `oidcLogin().oidcUser(TestUsers.daniel())` or `TestUsers.olivia()`.
- `oidcLogin()` defaults to a client registration named `test`. Pass
  `.clientRegistration(clientRegistrations.findByRegistrationId("keycloak"))` when the behaviour
  depends on the real registration, as sign-out does.
- `oidcLogin()` issues an opaque access token (`"access-token"`), so code must cope with tokens
  that are not JWTs.
- Persistence uses `@DataJpaTest` with a fixed `Clock`. Pure logic uses plain unit tests.
- Tests use the `test` profile (`src/test/resources/application-test.properties`) and must not need
  Docker, Keycloak or network access.

## Verifying changes

1. `./mvnw test`: all tests must pass.
2. For UI, security or Keycloak changes, also run the app and walk through the journey: landing →
   sign in as `daniel.hughes` → dashboard and token tabs → `/admin` gives 403 → sign out (Keycloak
   must ask for the password again) → sign in as `olivia.bennett` → Administration. Check at desktop
   and phone widths.
3. Report exactly what was and was not verified.

## Workflow expectations

- Plan non-trivial changes before editing, and confirm product decisions (copy, scope, visuals) with
  the user rather than assuming.
- Keep changes focused. Don't reformat or refactor unrelated code.
- Don't commit, push or delete local data (`data/`, Docker volumes) unless asked. The project owner
  personally reviews all changes before committing.
- Update `README.md` and `docs/` when behaviour, configuration or commands change.
