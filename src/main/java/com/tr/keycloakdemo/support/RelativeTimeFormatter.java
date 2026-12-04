package com.tr.keycloakdemo.support;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import org.springframework.stereotype.Component;

/**
 * Formats instants for display in UK English, either relative to now ("3 minutes ago",
 * "in 5 minutes") or absolute ("4 Dec 2026, 14:32 GMT"), in the configured time zone.
 */
@Component
public class RelativeTimeFormatter {

  private static final long SECONDS_PER_MINUTE = 60;
  private static final long SECONDS_PER_HOUR = 3_600;
  private static final long SECONDS_PER_DAY = 86_400;
  private static final long DAYS_SHOWN_RELATIVELY = 7;
  private static final String JUST_NOW = "just now";

  private final Clock clock;
  private final DateTimeFormatter absoluteFormat;
  private final DateTimeFormatter dateFormat;

  /**
   * Creates a formatter that reads the current time, and the display zone, from the clock.
   *
   * @param clock source of "now" and of the display time zone
   */
  public RelativeTimeFormatter(Clock clock) {
    this.clock = clock;
    this.absoluteFormat = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm z", Locale.UK)
        .withZone(clock.getZone());
    this.dateFormat = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.UK)
        .withZone(clock.getZone());
  }

  /**
   * Prepares an instant for display in both relative and absolute form.
   *
   * @param instant the moment to display
   * @return the display forms of the instant
   */
  public DisplayTime toDisplayTime(Instant instant) {
    return new DisplayTime(formatRelative(instant), formatAbsolute(instant), instant.toString());
  }

  /**
   * Formats an instant relative to now. Instants more than a week away fall back to a date.
   *
   * @param instant the moment to describe
   * @return e.g. {@code "just now"}, {@code "3 minutes ago"}, {@code "in 2 hours"}
   */
  public String formatRelative(Instant instant) {
    final long seconds = Duration.between(clock.instant(), instant).getSeconds();
    final long magnitude = Math.abs(seconds);
    if (magnitude < SECONDS_PER_MINUTE) {
      return JUST_NOW;
    }
    if (magnitude >= DAYS_SHOWN_RELATIVELY * SECONDS_PER_DAY) {
      return dateFormat.format(instant);
    }
    final String amount = describeAmount(magnitude);
    return seconds < 0 ? amount + " ago" : "in " + amount;
  }

  /**
   * Formats an instant as an absolute date and time with the zone abbreviation.
   *
   * @param instant the moment to format
   * @return e.g. {@code "4 Dec 2026, 14:32 GMT"}
   */
  public String formatAbsolute(Instant instant) {
    return absoluteFormat.format(instant);
  }

  private static String describeAmount(long seconds) {
    if (seconds < SECONDS_PER_HOUR) {
      return pluralise(seconds / SECONDS_PER_MINUTE, "minute");
    }
    if (seconds < SECONDS_PER_DAY) {
      return pluralise(seconds / SECONDS_PER_HOUR, "hour");
    }
    return pluralise(seconds / SECONDS_PER_DAY, "day");
  }

  private static String pluralise(long count, String unit) {
    return count + " " + unit + (count == 1 ? "" : "s");
  }
}
