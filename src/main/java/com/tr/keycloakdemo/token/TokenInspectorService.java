package com.tr.keycloakdemo.token;

import java.time.Instant;
import java.util.Base64;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.tr.keycloakdemo.support.RelativeTimeFormatter;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * Decodes JSON Web Tokens for display. Signatures are not verified here: the tokens shown were
 * obtained by this application directly from Keycloak and are only being presented, not trusted.
 */
@Service
public class TokenInspectorService {

  private static final int JWT_PART_COUNT = 3;
  private static final String YES = "Yes";
  private static final String NO = "No";
  private static final TypeReference<Map<String, Object>> CLAIMS_TYPE = new TypeReference<>() {
  };

  private static final Set<String> TIME_CLAIMS = Set.of("exp", "iat", "nbf", "auth_time");

  private static final Map<String, String> CLAIM_LABELS = Map.ofEntries(
      Map.entry("iss", "Issuer"),
      Map.entry("sub", "Subject"),
      Map.entry("aud", "Audience"),
      Map.entry("exp", "Expires"),
      Map.entry("iat", "Issued"),
      Map.entry("nbf", "Not valid before"),
      Map.entry("auth_time", "Authenticated"),
      Map.entry("jti", "Token ID"),
      Map.entry("typ", "Token type"),
      Map.entry("azp", "Authorised party"),
      Map.entry("sid", "Session ID"),
      Map.entry("acr", "Authentication level"),
      Map.entry("nonce", "Nonce"),
      Map.entry("at_hash", "Access token hash"),
      Map.entry("scope", "Scopes"),
      Map.entry("name", "Full name"),
      Map.entry("given_name", "First name"),
      Map.entry("family_name", "Last name"),
      Map.entry("preferred_username", "Username"),
      Map.entry("email", "Email"),
      Map.entry("email_verified", "Email verified"),
      Map.entry("roles", "Roles"),
      Map.entry("realm_access", "Realm access"),
      Map.entry("resource_access", "Client access"),
      Map.entry("allowed-origins", "Allowed origins"));

  private final JsonMapper jsonMapper;
  private final RelativeTimeFormatter timeFormatter;

  /**
   * Creates the service.
   *
   * @param jsonMapper parses and prints token JSON
   * @param timeFormatter formats time claims
   */
  public TokenInspectorService(JsonMapper jsonMapper, RelativeTimeFormatter timeFormatter) {
    this.jsonMapper = jsonMapper;
    this.timeFormatter = timeFormatter;
  }

  /**
   * Decodes an encoded JWT for display.
   *
   * @param rawToken the encoded token, {@code header.payload.signature}
   * @return the decoded token with labelled claims
   * @throws InvalidTokenFormatException if the token is not a well-formed JWT
   */
  public TokenView inspect(String rawToken) {
    if (rawToken == null) {
      throw new InvalidTokenFormatException("Token is missing", null);
    }
    final String[] parts = rawToken.split("\\.");
    if (parts.length != JWT_PART_COUNT) {
      throw new InvalidTokenFormatException(
          "Expected " + JWT_PART_COUNT + " token segments but found " + parts.length, null);
    }
    final Map<String, Object> header = decodePart(parts[0], "header");
    final Map<String, Object> payload = decodePart(parts[1], "payload");
    final List<TokenClaimView> claims = payload.entrySet().stream()
        .map(claim -> toClaimView(claim.getKey(), claim.getValue()))
        .toList();
    return new TokenView(
        rawToken,
        String.valueOf(header.getOrDefault("alg", "unknown")),
        claims,
        prettyPrint(header),
        prettyPrint(payload));
  }

  private Map<String, Object> decodePart(String encoded, String partName) {
    try {
      final byte[] json = Base64.getUrlDecoder().decode(encoded);
      return jsonMapper.readValue(json, CLAIMS_TYPE);
    } catch (IllegalArgumentException | JacksonException e) {
      throw new InvalidTokenFormatException("Token " + partName + " is not valid JSON", e);
    }
  }

  private TokenClaimView toClaimView(String name, Object value) {
    final String label = CLAIM_LABELS.getOrDefault(name, name);
    if (TIME_CLAIMS.contains(name) && value instanceof Number seconds) {
      final Instant instant = Instant.ofEpochSecond(seconds.longValue());
      return new TokenClaimView(
          name, label, timeFormatter.formatAbsolute(instant), timeFormatter.formatRelative(instant));
    }
    return new TokenClaimView(name, label, formatValue(value), null);
  }

  private String formatValue(Object value) {
    if (value instanceof Boolean flag) {
      return flag ? YES : NO;
    }
    if (value instanceof Collection<?> values && values.stream().allMatch(String.class::isInstance)) {
      return values.stream().map(String.class::cast).collect(Collectors.joining(", "));
    }
    if (value instanceof Map<?, ?> || value instanceof Collection<?>) {
      return jsonMapper.writeValueAsString(value);
    }
    return String.valueOf(value);
  }

  private String prettyPrint(Map<String, Object> json) {
    return jsonMapper.writerWithDefaultPrettyPrinter().writeValueAsString(json);
  }
}
