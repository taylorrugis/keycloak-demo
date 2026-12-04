package com.tr.keycloakdemo.audit;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

import com.tr.keycloakdemo.TestUsers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;

@DataJpaTest
@Import({LoginAuditService.class, LoginAuditServiceTest.FixedClockConfig.class})
class LoginAuditServiceTest {

  /** 4 Dec 2026, 10:00 in London (GMT, so also 10:00 UTC). */
  private static final Instant NOW = Instant.parse("2026-12-04T10:00:00Z");
  private static final ClientDetails CLIENT = new ClientDetails("127.0.0.1", "Test agent");

  @Autowired
  private LoginAuditService auditService;

  @Autowired
  private LoginEventRepository repository;

  @TestConfiguration
  static class FixedClockConfig {
    @Bean
    Clock clock() {
      return Clock.fixed(NOW, ZoneId.of("Europe/London"));
    }
  }

  @Test
  void recordsLoginWithUserAndClientDetails() {
    auditService.recordLogin(TestUsers.daniel(), CLIENT);

    final List<LoginEvent> events = repository.findAll();
    assertThat(events).singleElement().satisfies(event -> {
      assertThat(event.getSubject()).isEqualTo(TestUsers.DANIEL_SUBJECT);
      assertThat(event.getUsername()).isEqualTo("daniel.hughes");
      assertThat(event.getEmail()).isEqualTo("daniel.hughes@meridian.example");
      assertThat(event.getType()).isEqualTo(LoginEventType.LOGIN);
      assertThat(event.getOccurredAt()).isEqualTo(NOW);
      assertThat(event.getIpAddress()).isEqualTo("127.0.0.1");
      assertThat(event.getUserAgent()).isEqualTo("Test agent");
      assertThat(event.getSessionId()).isEqualTo("session-daniel.hughes");
    });
  }

  @Test
  void truncatesOverlongUserAgents() {
    final String longAgent = "x".repeat(LoginEvent.MAX_USER_AGENT_LENGTH + 50);

    auditService.recordLogin(TestUsers.daniel(), new ClientDetails("10.0.0.1", longAgent));

    assertThat(repository.findAll().getFirst().getUserAgent())
        .hasSize(LoginEvent.MAX_USER_AGENT_LENGTH);
  }

  @Test
  void reportsNoPreviousSignInOnFirstVisit() {
    auditService.recordLogin(TestUsers.daniel(), CLIENT);

    assertThat(auditService.findPreviousSignIn(TestUsers.DANIEL_SUBJECT)).isEmpty();
    assertThat(auditService.countSignIns(TestUsers.DANIEL_SUBJECT)).isEqualTo(1);
  }

  @Test
  void findsPreviousSignInAndIgnoresLogouts() {
    final Instant earlier = NOW.minusSeconds(86_400);
    saveEvent(TestUsers.daniel(), LoginEventType.LOGIN, earlier);
    saveEvent(TestUsers.daniel(), LoginEventType.LOGOUT, earlier.plusSeconds(600));
    auditService.recordLogin(TestUsers.daniel(), CLIENT);

    assertThat(auditService.findPreviousSignIn(TestUsers.DANIEL_SUBJECT)).contains(earlier);
    assertThat(auditService.countSignIns(TestUsers.DANIEL_SUBJECT)).isEqualTo(2);
    assertThat(auditService.findRecentActivity(TestUsers.DANIEL_SUBJECT))
        .extracting(LoginEvent::getType)
        .containsExactly(LoginEventType.LOGIN, LoginEventType.LOGOUT, LoginEventType.LOGIN);
  }

  @Test
  void summarisesUniqueUsersAndSignInsTodayAndThisWeek() {
    final Instant yesterday = NOW.minusSeconds(86_400);
    final Instant lastMonth = NOW.minusSeconds(30L * 86_400);
    saveEvent(TestUsers.daniel(), LoginEventType.LOGIN, NOW.minusSeconds(3_600));
    saveEvent(TestUsers.daniel(), LoginEventType.LOGOUT, NOW.minusSeconds(1_800));
    saveEvent(TestUsers.olivia(), LoginEventType.LOGIN, yesterday);
    saveEvent(TestUsers.olivia(), LoginEventType.LOGIN, lastMonth);

    final AdminSummary summary = auditService.summarise();

    assertThat(summary).isEqualTo(new AdminSummary(2, 1, 2));
  }

  @Test
  void startsTodayAtLocalMidnight() {
    final Instant justBeforeMidnight =
        NOW.atZone(ZoneOffset.UTC).toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant()
            .minusSeconds(1);
    saveEvent(TestUsers.daniel(), LoginEventType.LOGIN, justBeforeMidnight);

    assertThat(auditService.summarise().signInsToday()).isZero();
  }

  @Test
  void searchesByUserAndTypeNewestFirst() {
    saveEvent(TestUsers.daniel(), LoginEventType.LOGIN, NOW.minusSeconds(300));
    saveEvent(TestUsers.daniel(), LoginEventType.LOGOUT, NOW.minusSeconds(200));
    saveEvent(TestUsers.olivia(), LoginEventType.LOGIN, NOW.minusSeconds(100));

    final Page<LoginEvent> danielLogins =
        auditService.searchActivity("daniel.hughes", LoginEventType.LOGIN, 0);
    final Page<LoginEvent> everything = auditService.searchActivity(null, null, 0);

    assertThat(danielLogins.getContent()).singleElement()
        .extracting(LoginEvent::getOccurredAt).isEqualTo(NOW.minusSeconds(300));
    assertThat(everything.getContent())
        .extracting(LoginEvent::getUsername)
        .containsExactly("olivia.bennett", "daniel.hughes", "daniel.hughes");
    assertThat(auditService.listUsernames()).containsExactly("daniel.hughes", "olivia.bennett");
  }

  @Test
  void pagesAdminResults() {
    for (int i = 0; i < LoginAuditService.ADMIN_PAGE_SIZE + 5; i++) {
      saveEvent(TestUsers.daniel(), LoginEventType.LOGIN, NOW.minusSeconds(i));
    }

    final Page<LoginEvent> secondPage = auditService.searchActivity(null, null, 1);

    assertThat(secondPage.getNumberOfElements()).isEqualTo(5);
    assertThat(secondPage.getTotalElements()).isEqualTo(LoginAuditService.ADMIN_PAGE_SIZE + 5);
  }

  private void saveEvent(OidcUser user, LoginEventType type, Instant occurredAt) {
    repository.save(LoginEvent.builder()
        .subject(user.getSubject())
        .username(user.getPreferredUsername())
        .email(user.getEmail())
        .type(type)
        .occurredAt(occurredAt)
        .ipAddress("127.0.0.1")
        .userAgent("Test agent")
        .build());
  }
}
