package com.tr.keycloakdemo.token;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.tr.keycloakdemo.TestUsers;
import com.tr.keycloakdemo.support.RelativeTimeFormatter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.json.JsonMapper;

class TokenInspectorServiceTest {

  private static final Instant NOW = Instant.parse("2026-12-04T14:32:00Z");

  private final TokenInspectorService inspector = new TokenInspectorService(
      JsonMapper.builder().build(),
      new RelativeTimeFormatter(Clock.fixed(NOW, ZoneId.of("Europe/London"))));

  @Test
  void decodesClaimsWithFriendlyLabelsInTokenOrder() {
    final Map<String, Object> claims = new LinkedHashMap<>();
    claims.put("sub", "abc-123");
    claims.put("custom_claim", "custom value");
    claims.put("email_verified", true);

    final TokenView token = inspector.inspect(TestUsers.encodeJwt(claims));

    assertThat(token.algorithm()).isEqualTo("RS256");
    assertThat(token.claims()).containsExactly(
        new TokenClaimView("sub", "Subject", "abc-123", null),
        new TokenClaimView("custom_claim", "custom_claim", "custom value", null),
        new TokenClaimView("email_verified", "Email verified", "Yes", null));
  }

  @Test
  void formatsTimeClaimsAsUkDatesWithRelativeHint() {
    final long expiresAt = NOW.plusSeconds(300).getEpochSecond();

    final TokenView token = inspector.inspect(TestUsers.encodeJwt(Map.of("exp", expiresAt)));

    assertThat(token.claims()).containsExactly(
        new TokenClaimView("exp", "Expires", "4 Dec 2026, 14:37 GMT", "in 5 minutes"));
  }

  @Test
  void joinsStringListsAndKeepsRawTokenAndJson() {
    final String raw = TestUsers.encodeJwt(Map.of("roles", List.of("admin", "user")));

    final TokenView token = inspector.inspect(raw);

    assertThat(token.claims().getFirst().value()).isEqualTo("admin, user");
    assertThat(token.raw()).isEqualTo(raw);
    assertThat(token.payloadJson()).contains("\"roles\"").contains("\"admin\"");
    assertThat(token.headerJson()).contains("\"alg\" : \"RS256\"");
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "not-a-token", "a.b", "!!!.@@@.###"})
  void rejectsMalformedTokens(String raw) {
    assertThatThrownBy(() -> inspector.inspect(raw))
        .isInstanceOf(InvalidTokenFormatException.class);
  }

  @Test
  void rejectsMissingToken() {
    assertThatThrownBy(() -> inspector.inspect(null))
        .isInstanceOf(InvalidTokenFormatException.class)
        .hasMessage("Token is missing");
  }
}
