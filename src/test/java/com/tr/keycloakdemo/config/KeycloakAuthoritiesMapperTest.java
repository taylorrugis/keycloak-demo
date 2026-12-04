package com.tr.keycloakdemo.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Collection;
import java.util.List;

import com.tr.keycloakdemo.TestUsers;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUserAuthority;

class KeycloakAuthoritiesMapperTest {

  private final KeycloakAuthoritiesMapper mapper = new KeycloakAuthoritiesMapper();

  @Test
  void addsRoleAuthoritiesFromRolesClaimAndKeepsExistingOnes() {
    final OidcUser olivia = TestUsers.olivia();
    final OidcUserAuthority oidcAuthority = new OidcUserAuthority(olivia.getIdToken());
    final SimpleGrantedAuthority scope = new SimpleGrantedAuthority("SCOPE_openid");

    final Collection<? extends GrantedAuthority> mapped =
        mapper.mapAuthorities(List.of(oidcAuthority, scope));

    assertThat(AuthorityUtils.authorityListToSet(mapped))
        .contains("ROLE_ADMIN", "ROLE_USER", "ROLE_DEFAULT-ROLES-DEMO", "SCOPE_openid");
  }

  @Test
  void returnsAuthoritiesUnchangedWhenTokenHasNoRolesClaim() {
    final SimpleGrantedAuthority scope = new SimpleGrantedAuthority("SCOPE_openid");

    final Collection<? extends GrantedAuthority> mapped = mapper.mapAuthorities(List.of(scope));

    assertThat(AuthorityUtils.authorityListToSet(mapped)).containsExactly("SCOPE_openid");
  }
}
