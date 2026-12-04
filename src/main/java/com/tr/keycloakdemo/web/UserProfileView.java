package com.tr.keycloakdemo.web;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import com.tr.keycloakdemo.config.KeycloakAuthoritiesMapper;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;

/**
 * The signed-in user's profile, prepared for display.
 *
 * @param subject Keycloak's stable user identifier
 * @param displayName full name, falling back to the username
 * @param initials up to two initials for the avatar
 * @param username Keycloak username
 * @param email email address, may be {@code null}
 * @param emailVerified whether Keycloak has verified the email address
 * @param roles application roles, excluding Keycloak's built-in housekeeping roles
 */
public record UserProfileView(
    String subject,
    String displayName,
    String initials,
    String username,
    String email,
    boolean emailVerified,
    List<String> roles) {

  private static final String DEFAULT_ROLES_PREFIX = "default-roles-";
  private static final Set<String> HOUSEKEEPING_ROLES = Set.of("offline_access", "uma_authorization");
  private static final int MAX_INITIALS = 2;
  private static final String UNKNOWN_INITIAL = "?";

  /**
   * Builds the profile from an authenticated OpenID Connect user.
   *
   * @param user the signed-in user
   * @return the user's profile
   */
  public static UserProfileView from(OidcUser user) {
    final String username =
        user.getPreferredUsername() != null ? user.getPreferredUsername() : user.getSubject();
    final String displayName = findDisplayName(user, username);
    return new UserProfileView(
        user.getSubject(),
        displayName,
        toInitials(displayName),
        username,
        user.getEmail(),
        Boolean.TRUE.equals(user.getEmailVerified()),
        findApplicationRoles(user));
  }

  /** Returns whether the user holds the given application role. */
  public boolean hasRole(String role) {
    return roles.contains(role);
  }

  private static String findDisplayName(OidcUser user, String username) {
    if (user.getFullName() != null && !user.getFullName().isBlank()) {
      return user.getFullName();
    }
    final String joined = Arrays.stream(new String[] {user.getGivenName(), user.getFamilyName()})
        .filter(part -> part != null && !part.isBlank())
        .collect(Collectors.joining(" "));
    return joined.isEmpty() ? username : joined;
  }

  private static String toInitials(String displayName) {
    final String initials = Arrays.stream(displayName.trim().split("[\\s._-]+"))
        .filter(word -> !word.isEmpty())
        .limit(MAX_INITIALS)
        .map(word -> word.substring(0, 1).toUpperCase(Locale.UK))
        .collect(Collectors.joining());
    return initials.isEmpty() ? UNKNOWN_INITIAL : initials;
  }

  private static List<String> findApplicationRoles(OidcUser user) {
    final List<String> roles = user.getClaimAsStringList(KeycloakAuthoritiesMapper.ROLES_CLAIM);
    if (roles == null) {
      return List.of();
    }
    return roles.stream()
        .filter(role -> !role.startsWith(DEFAULT_ROLES_PREFIX))
        .filter(role -> !HOUSEKEEPING_ROLES.contains(role))
        .sorted()
        .toList();
  }
}
