package com.tr.keycloakdemo.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RelativeTimeFormatterTest {

  private static final Instant NOW = Instant.parse("2026-12-04T14:32:00Z");

  private final RelativeTimeFormatter formatter =
      new RelativeTimeFormatter(Clock.fixed(NOW, ZoneId.of("Europe/London")));

  @ParameterizedTest
  @CsvSource({
      "-30, just now",
      "-60, 1 minute ago",
      "-180, 3 minutes ago",
      "-3600, 1 hour ago",
      "-7200, 2 hours ago",
      "-86400, 1 day ago",
      "-518400, 6 days ago",
      "300, in 5 minutes",
      "36000, in 10 hours",
  })
  void formatsInstantsRelativeToNow(long offsetSeconds, String expected) {
    assertThat(formatter.formatRelative(NOW.plusSeconds(offsetSeconds))).isEqualTo(expected);
  }

  @Test
  void fallsBackToDateBeyondOneWeek() {
    assertThat(formatter.formatRelative(NOW.minus(Duration.ofDays(10)))).isEqualTo("24 Nov 2026");
  }

  @Test
  void formatsAbsoluteTimeInUkStyleWithZone() {
    assertThat(formatter.formatAbsolute(NOW)).isEqualTo("4 Dec 2026, 14:32 GMT");
  }

  @Test
  void formatsAbsoluteTimeInBritishSummerTime() {
    assertThat(formatter.formatAbsolute(Instant.parse("2026-07-01T09:05:00Z")))
        .isEqualTo("1 Jul 2026, 10:05 BST");
  }

  @Test
  void buildsDisplayTimeWithAllForms() {
    final DisplayTime displayTime = formatter.toDisplayTime(NOW.minusSeconds(120));

    assertThat(displayTime.relative()).isEqualTo("2 minutes ago");
    assertThat(displayTime.absolute()).isEqualTo("4 Dec 2026, 14:30 GMT");
    assertThat(displayTime.iso()).isEqualTo("2026-12-04T14:30:00Z");
  }
}
