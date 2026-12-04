package com.tr.keycloakdemo.web;

import java.util.List;
import java.util.Locale;

import com.tr.keycloakdemo.audit.LoginEvent;
import com.tr.keycloakdemo.support.RelativeTimeFormatter;
import com.tr.keycloakdemo.support.UserAgentDescriber;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Converts audit events into rows for the activity tables. */
@Component
@RequiredArgsConstructor
public class ActivityRowMapper {

  private final RelativeTimeFormatter timeFormatter;
  private final UserAgentDescriber userAgentDescriber;

  /**
   * Converts events into display rows, keeping their order.
   *
   * @param events audit events
   * @return one row per event
   */
  public List<ActivityRow> toRows(List<LoginEvent> events) {
    return events.stream().map(this::toRow).toList();
  }

  private ActivityRow toRow(LoginEvent event) {
    return new ActivityRow(
        event.getType().name().toLowerCase(Locale.ROOT),
        event.getType().getLabel(),
        timeFormatter.toDisplayTime(event.getOccurredAt()),
        userAgentDescriber.describe(event.getUserAgent()),
        event.getIpAddress(),
        event.getUsername(),
        event.getEmail());
  }
}
