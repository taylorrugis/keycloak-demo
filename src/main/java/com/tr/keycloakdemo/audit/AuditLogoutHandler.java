package com.tr.keycloakdemo.audit;

import com.tr.keycloakdemo.support.ClientIpResolver;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.stereotype.Component;

/** Records a sign-out event before the session is cleared. */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuditLogoutHandler implements LogoutHandler {

  private final LoginAuditService auditService;
  private final ClientIpResolver ipResolver;

  @Override
  public void logout(
      HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
    if (authentication == null || !(authentication.getPrincipal() instanceof OidcUser user)) {
      return;
    }
    try {
      auditService.recordLogout(user, ClientDetails.from(request, ipResolver));
    } catch (DataAccessException e) {
      // Signing out must always succeed, even if the audit trail cannot be written.
      log.error("Could not record sign-out for subject {}", user.getSubject(), e);
    }
  }
}
