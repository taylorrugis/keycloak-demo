package com.tr.keycloakdemo.audit;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Records sign-in and sign-out events and answers questions about them. */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LoginAuditService {

  /** Number of events per page on the administration page. */
  public static final int ADMIN_PAGE_SIZE = 20;

  private static final Duration SEVEN_DAYS = Duration.ofDays(7);
  private static final String SESSION_ID_CLAIM = "sid";

  private final LoginEventRepository repository;
  private final Clock clock;

  /**
   * Records that a user has just signed in.
   *
   * @param user the authenticated OpenID Connect user
   * @param client the browser the user signed in from
   */
  @Transactional
  public void recordLogin(OidcUser user, ClientDetails client) {
    record(user, LoginEventType.LOGIN, client);
  }

  /**
   * Records that a user is signing out.
   *
   * @param user the OpenID Connect user being signed out
   * @param client the browser the user signed out from
   */
  @Transactional
  public void recordLogout(OidcUser user, ClientDetails client) {
    record(user, LoginEventType.LOGOUT, client);
  }

  /** Returns a user's ten most recent events, newest first. */
  public List<LoginEvent> findRecentActivity(String subject) {
    return repository.findTop10BySubjectOrderByOccurredAtDesc(subject);
  }

  /** Returns how many times a user has signed in. */
  public long countSignIns(String subject) {
    return repository.countBySubjectAndType(subject, LoginEventType.LOGIN);
  }

  /**
   * Returns when the user signed in before the current session, if ever.
   *
   * @param subject the user's Keycloak subject
   * @return the time of the second most recent sign-in, or empty on a first sign-in
   */
  public Optional<Instant> findPreviousSignIn(String subject) {
    final List<LoginEvent> latest =
        repository.findTop2BySubjectAndTypeOrderByOccurredAtDesc(subject, LoginEventType.LOGIN);
    if (latest.size() < 2) {
      return Optional.empty();
    }
    return Optional.of(latest.get(1).getOccurredAt());
  }

  /** Returns the headline figures for the administration page. */
  public AdminSummary summarise() {
    final Instant now = clock.instant();
    final Instant startOfToday = LocalDate.now(clock).atStartOfDay(clock.getZone()).toInstant();
    return new AdminSummary(
        repository.countDistinctSubjects(),
        repository.countByTypeAndOccurredAtGreaterThanEqual(LoginEventType.LOGIN, startOfToday),
        repository.countByTypeAndOccurredAtGreaterThanEqual(
            LoginEventType.LOGIN, now.minus(SEVEN_DAYS)));
  }

  /**
   * Searches all users' events, newest first.
   *
   * @param username only events for this username, or {@code null} for everyone
   * @param type only events of this type, or {@code null} for all types
   * @param page zero-based page number
   * @return one page of matching events
   */
  public Page<LoginEvent> searchActivity(String username, LoginEventType type, int page) {
    final PageRequest pageRequest =
        PageRequest.of(page, ADMIN_PAGE_SIZE, Sort.by(Sort.Direction.DESC, "occurredAt"));
    return repository.findAll(matching(username, type), pageRequest);
  }

  /** Lists every username with recorded activity, alphabetically. */
  public List<String> listUsernames() {
    return repository.findDistinctUsernames();
  }

  private void record(OidcUser user, LoginEventType type, ClientDetails client) {
    final String username =
        user.getPreferredUsername() != null ? user.getPreferredUsername() : user.getSubject();
    final LoginEvent event = LoginEvent.builder()
        .subject(user.getSubject())
        .username(username)
        .email(user.getEmail())
        .type(type)
        .occurredAt(clock.instant())
        .ipAddress(client.ipAddress())
        .userAgent(client.userAgent())
        .sessionId(user.getClaimAsString(SESSION_ID_CLAIM))
        .build();
    repository.save(event);
    log.info("Recorded {} for subject {}", type, user.getSubject());
  }

  private static Specification<LoginEvent> matching(String username, LoginEventType type) {
    return (root, query, criteria) -> {
      final List<Predicate> predicates = new ArrayList<>();
      if (username != null && !username.isBlank()) {
        predicates.add(criteria.equal(root.get("username"), username));
      }
      if (type != null) {
        predicates.add(criteria.equal(root.get("type"), type));
      }
      return criteria.and(predicates.toArray(Predicate[]::new));
    };
  }
}
