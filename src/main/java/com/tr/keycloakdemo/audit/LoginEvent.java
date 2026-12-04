package com.tr.keycloakdemo.audit;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** One sign-in or sign-out by a Keycloak user, as observed by this application. */
@Entity
@Table(
    name = "login_event",
    indexes = {
        @Index(name = "idx_login_event_subject_time", columnList = "subject, occurred_at"),
        @Index(name = "idx_login_event_time", columnList = "occurred_at"),
    })
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LoginEvent {

  static final int MAX_USER_AGENT_LENGTH = 512;

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  /** Keycloak's stable user identifier (the {@code sub} claim). */
  @Column(nullable = false, length = 64)
  private String subject;

  @Column(nullable = false, length = 255)
  private String username;

  @Column(length = 255)
  private String email;

  @Enumerated(EnumType.STRING)
  @Column(name = "event_type", nullable = false, length = 16)
  private LoginEventType type;

  @Column(name = "occurred_at", nullable = false)
  private Instant occurredAt;

  @Column(name = "ip_address", length = 45)
  private String ipAddress;

  @Column(name = "user_agent", length = MAX_USER_AGENT_LENGTH)
  private String userAgent;

  /** Keycloak session identifier (the {@code sid} claim), linking events of one session. */
  @Column(name = "session_id", length = 64)
  private String sessionId;

  @Builder
  private LoginEvent(
      String subject,
      String username,
      String email,
      LoginEventType type,
      Instant occurredAt,
      String ipAddress,
      String userAgent,
      String sessionId) {
    this.subject = subject;
    this.username = username;
    this.email = email;
    this.type = type;
    this.occurredAt = occurredAt;
    this.ipAddress = ipAddress;
    this.userAgent = truncate(userAgent, MAX_USER_AGENT_LENGTH);
    this.sessionId = sessionId;
  }

  private static String truncate(String value, int maxLength) {
    if (value == null || value.length() <= maxLength) {
      return value;
    }
    return value.substring(0, maxLength);
  }
}
