package com.tr.keycloakdemo.config;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.authority.mapping.GrantedAuthoritiesMapper;
import org.springframework.security.oauth2.core.oidc.user.OidcUserAuthority;
import org.springframework.stereotype.Component;

/**
 * Turns the Keycloak realm roles carried in the ID token's {@code roles} claim into Spring
 * Security {@code ROLE_*} authorities, so that {@code hasRole("ADMIN")} works as expected.
 *
 * <p>The {@code roles} claim is added by a protocol mapper on the client in the realm import.
 */
@Component
public class KeycloakAuthoritiesMapper implements GrantedAuthoritiesMapper {

  /** Name of the ID token claim that lists the user's realm roles. */
  public static final String ROLES_CLAIM = "roles";

  private static final String ROLE_PREFIX = "ROLE_";

  @Override
  public Collection<? extends GrantedAuthority> mapAuthorities(
      Collection<? extends GrantedAuthority> authorities) {
    final Set<GrantedAuthority> mapped = new HashSet<>(authorities);
    for (GrantedAuthority authority : authorities) {
      if (authority instanceof OidcUserAuthority oidcAuthority) {
        mapped.addAll(toRoleAuthorities(oidcAuthority));
      }
    }
    return mapped;
  }

  private List<GrantedAuthority> toRoleAuthorities(OidcUserAuthority authority) {
    final List<String> roles = authority.getIdToken().getClaimAsStringList(ROLES_CLAIM);
    if (roles == null) {
      return List.of();
    }
    return roles.stream()
        .map(role -> (GrantedAuthority) new SimpleGrantedAuthority(
            ROLE_PREFIX + role.toUpperCase(Locale.ROOT)))
        .toList();
  }
}
