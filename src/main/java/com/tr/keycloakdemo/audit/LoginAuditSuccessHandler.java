package com.tr.keycloakdemo.audit;

import java.io.IOException;

import com.tr.keycloakdemo.support.ClientIpResolver;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

/**
 * Records each successful Keycloak sign-in, then sends the user on to the page they originally
 * asked for, or to the dashboard.
 */
@Slf4j
@Component
public class LoginAuditSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {

  /** Where users land after signing in when they did not request a specific page. */
  public static final String DEFAULT_TARGET = "/dashboard";

  private final LoginAuditService auditService;
  private final ClientIpResolver ipResolver;

  /**
   * Creates the handler.
   *
   * @param auditService records the sign-in
   * @param ipResolver resolves the client IP address
   */
  public LoginAuditSuccessHandler(LoginAuditService auditService, ClientIpResolver ipResolver) {
    this.auditService = auditService;
    this.ipResolver = ipResolver;
    setDefaultTargetUrl(DEFAULT_TARGET);
  }

  @Override
  public void onAuthenticationSuccess(
      HttpServletRequest request, HttpServletResponse response, Authentication authentication)
      throws IOException, ServletException {
    if (authentication.getPrincipal() instanceof OidcUser user) {
      recordLogin(user, request);
    }
    super.onAuthenticationSuccess(request, response, authentication);
  }

  private void recordLogin(OidcUser user, HttpServletRequest request) {
    try {
      auditService.recordLogin(user, ClientDetails.from(request, ipResolver));
    } catch (DataAccessException e) {
      // A failed audit write should not stop an otherwise valid sign-in.
      log.error("Could not record sign-in for subject {}", user.getSubject(), e);
    }
  }
}
