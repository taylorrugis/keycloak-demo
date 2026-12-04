package com.tr.keycloakdemo.web;

import com.tr.keycloakdemo.audit.LoginAuditSuccessHandler;
import com.tr.keycloakdemo.config.SecurityConfig;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Starts the sign-in journey, checking first that Keycloak is reachable, and explains failed
 * sign-ins.
 */
@Controller
@RequiredArgsConstructor
public class SignInController {

  static final String IDP_UNAVAILABLE_VIEW = "error/idp-unavailable";
  static final String SIGN_IN_PROBLEM_VIEW = "sign-in-problem";

  private final IdentityProviderStatus identityProviderStatus;

  /**
   * Sends the browser to Keycloak's login page, or explains that Keycloak is unavailable.
   *
   * @param authentication current authentication, if any
   * @param response used to set a 503 status when Keycloak is down
   * @return a redirect, or the unavailable view
   */
  @GetMapping(SecurityConfig.SIGN_IN_PATH)
  public String signIn(Authentication authentication, HttpServletResponse response) {
    if (isSignedIn(authentication)) {
      return "redirect:" + LoginAuditSuccessHandler.DEFAULT_TARGET;
    }
    if (!identityProviderStatus.isAvailable()) {
      response.setStatus(HttpStatus.SERVICE_UNAVAILABLE.value());
      return IDP_UNAVAILABLE_VIEW;
    }
    return "redirect:" + SecurityConfig.AUTHORIZATION_PATH;
  }

  /**
   * Explains a sign-in that Keycloak could not complete.
   *
   * @param response used to set a 503 status when Keycloak is down
   * @return the unavailable view if Keycloak is down, otherwise the general problem view
   */
  @GetMapping(SecurityConfig.SIGN_IN_PROBLEM_PATH)
  public String signInProblem(HttpServletResponse response) {
    if (!identityProviderStatus.isAvailable()) {
      response.setStatus(HttpStatus.SERVICE_UNAVAILABLE.value());
      return IDP_UNAVAILABLE_VIEW;
    }
    return SIGN_IN_PROBLEM_VIEW;
  }

  private static boolean isSignedIn(Authentication authentication) {
    return authentication != null
        && authentication.isAuthenticated()
        && !(authentication instanceof AnonymousAuthenticationToken);
  }
}
