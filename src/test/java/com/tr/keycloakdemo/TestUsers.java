package com.tr.keycloakdemo;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;

/** Builds Keycloak-like OpenID Connect users and tokens for tests. */
public final class TestUsers {

  /** Subject of the standard test user. */
  public static final String DANIEL_SUBJECT = "5d1e2b77-7e0f-4c1b-9a51-2f7f2d0c9a10";

  /** Issue time used for every test token. */
  public static final Instant ISSUED_AT = Instant.parse("2026-12-04T14:30:00Z");

  private static final Base64.Encoder URL_ENCODER = Base64.getUrlEncoder().withoutPadding();
  private static final String ISSUER = "http://localhost:8180/realms/demo";

  private TestUsers() {
  }

  /** Returns Daniel Hughes, a standard user. */
  public static OidcUser daniel() {
    return user(DANIEL_SUBJECT, "daniel.hughes", "Daniel", "Hughes",
        List.of("default-roles-demo", "offline_access", "uma_authorization", "user"));
  }

  /** Returns Olivia Bennett, an administrator. */
  public static OidcUser olivia() {
    return user("9b0c4e1a-3f5d-4d7e-8a2b-6c1f0e9d8b7a", "olivia.bennett", "Olivia", "Bennett",
        List.of("default-roles-demo", "admin", "user"));
  }

  /**
   * Builds an OpenID Connect user with Keycloak-style claims.
   *
   * @param subject the {@code sub} claim
   * @param username the {@code preferred_username} claim
   * @param givenName the {@code given_name} claim
   * @param familyName the {@code family_name} claim
   * @param roles the {@code roles} claim
   * @return the user
   */
  public static OidcUser user(
      String subject, String username, String givenName, String familyName, List<String> roles) {
    final Map<String, Object> claims = new HashMap<>();
    claims.put("iss", ISSUER);
    claims.put("sub", subject);
    claims.put("preferred_username", username);
    claims.put("given_name", givenName);
    claims.put("family_name", familyName);
    claims.put("name", givenName + " " + familyName);
    claims.put("email", username + "@meridian.example");
    claims.put("email_verified", true);
    claims.put("roles", roles);
    claims.put("sid", "session-" + username);
    claims.put("auth_time", ISSUED_AT.getEpochSecond());
    final OidcIdToken idToken =
        new OidcIdToken(encodeJwt(claims), ISSUED_AT, ISSUED_AT.plusSeconds(300), claims);
    final List<GrantedAuthority> authorities = new ArrayList<>();
    authorities.add(new SimpleGrantedAuthority("OIDC_USER"));
    // Mirror KeycloakAuthoritiesMapper, which runs during a real sign-in.
    roles.forEach(role ->
        authorities.add(new SimpleGrantedAuthority("ROLE_" + role.toUpperCase(Locale.ROOT))));
    return new DefaultOidcUser(authorities, idToken, "preferred_username");
  }

  /**
   * Encodes claims as an unsigned-looking JWT ({@code header.payload.signature}).
   *
   * @param claims payload claims, serialised as simple JSON
   * @return the encoded token
   */
  public static String encodeJwt(Map<String, Object> claims) {
    final String header = "{\"alg\":\"RS256\",\"typ\":\"JWT\",\"kid\":\"test-key\"}";
    return encode(header) + "." + encode(toJson(claims)) + ".c2lnbmF0dXJl";
  }

  private static String encode(String json) {
    return URL_ENCODER.encodeToString(json.getBytes(StandardCharsets.UTF_8));
  }

  private static String toJson(Map<String, Object> claims) {
    final StringBuilder json = new StringBuilder("{");
    claims.forEach((name, value) -> {
      if (json.length() > 1) {
        json.append(',');
      }
      json.append('"').append(name).append("\":").append(toJsonValue(value));
    });
    return json.append('}').toString();
  }

  private static String toJsonValue(Object value) {
    if (value instanceof String text) {
      return "\"" + text + "\"";
    }
    if (value instanceof List<?> list) {
      return list.stream().map(TestUsers::toJsonValue).toList().toString().replace(", ", ",");
    }
    return String.valueOf(value);
  }
}
