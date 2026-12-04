package com.tr.keycloakdemo.web;

import java.time.Instant;

import com.tr.keycloakdemo.audit.LoginAuditService;
import com.tr.keycloakdemo.config.SecurityConfig;
import com.tr.keycloakdemo.support.DisplayTime;
import com.tr.keycloakdemo.support.RelativeTimeFormatter;
import com.tr.keycloakdemo.token.InvalidTokenFormatException;
import com.tr.keycloakdemo.token.TokenInspectorService;
import com.tr.keycloakdemo.token.TokenView;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.annotation.RegisteredOAuth2AuthorizedClient;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** The signed-in user's dashboard: profile, sign-in statistics, activity and tokens. */
@Slf4j
@Controller
@RequiredArgsConstructor
public class DashboardController {

  private final LoginAuditService auditService;
  private final ActivityRowMapper activityRowMapper;
  private final TokenInspectorService tokenInspector;
  private final RelativeTimeFormatter timeFormatter;

  /**
   * Shows the dashboard.
   *
   * @param user the signed-in user
   * @param authorizedClient holds the user's current access token
   * @param model view model
   * @return the dashboard view
   */
  @GetMapping("/dashboard")
  public String dashboard(
      @AuthenticationPrincipal OidcUser user,
      @RegisteredOAuth2AuthorizedClient(SecurityConfig.REGISTRATION_ID)
          OAuth2AuthorizedClient authorizedClient,
      Model model) {
    final String subject = user.getSubject();
    model.addAttribute("profile", UserProfileView.from(user));
    model.addAttribute("previousSignIn",
        auditService.findPreviousSignIn(subject).map(timeFormatter::toDisplayTime).orElse(null));
    model.addAttribute("totalSignIns", auditService.countSignIns(subject));
    model.addAttribute("sessionStarted", toDisplayTime(user.getAuthenticatedAt()));
    model.addAttribute("activity", activityRowMapper.toRows(auditService.findRecentActivity(subject)));
    model.addAttribute("idToken", inspectIfJwt(user.getIdToken().getTokenValue(), "ID"));
    model.addAttribute("accessToken",
        inspectIfJwt(authorizedClient.getAccessToken().getTokenValue(), "access"));
    return "dashboard";
  }

  /** Decodes a token for display, or returns {@code null} if it is opaque rather than a JWT. */
  private TokenView inspectIfJwt(String rawToken, String tokenName) {
    try {
      return tokenInspector.inspect(rawToken);
    } catch (InvalidTokenFormatException e) {
      log.warn("Cannot display the {} token: {}", tokenName, e.getMessage());
      return null;
    }
  }

  private DisplayTime toDisplayTime(Instant instant) {
    return instant == null ? null : timeFormatter.toDisplayTime(instant);
  }
}
