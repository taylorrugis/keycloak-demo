package com.tr.keycloakdemo.audit;

import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

/** Persistence for {@link LoginEvent}s. */
public interface LoginEventRepository
    extends JpaRepository<LoginEvent, Long>, JpaSpecificationExecutor<LoginEvent> {

  /** Returns a user's ten most recent events, newest first. */
  List<LoginEvent> findTop10BySubjectOrderByOccurredAtDesc(String subject);

  /** Returns a user's two most recent events of a type, newest first. */
  List<LoginEvent> findTop2BySubjectAndTypeOrderByOccurredAtDesc(
      String subject, LoginEventType type);

  /** Counts a user's events of a type. */
  long countBySubjectAndType(String subject, LoginEventType type);

  /** Counts events of a type at or after an instant. */
  long countByTypeAndOccurredAtGreaterThanEqual(LoginEventType type, Instant from);

  /** Counts distinct users who have any recorded event. */
  @Query("select count(distinct e.subject) from LoginEvent e")
  long countDistinctSubjects();

  /** Lists every username with recorded activity, alphabetically. */
  @Query("select distinct e.username from LoginEvent e order by e.username")
  List<String> findDistinctUsernames();
}
