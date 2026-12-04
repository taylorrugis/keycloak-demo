package com.tr.keycloakdemo.web;

import com.tr.keycloakdemo.config.MeridianProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Adds the values every page's navigation needs, including error pages. */
@ControllerAdvice
@RequiredArgsConstructor
public class GlobalModelAttributes {

  private final MeridianProperties properties;

  /** The signed-in user's profile, or {@code null} for anonymous visitors. */
  @ModelAttribute("currentUser")
  public UserProfileView currentUser(@AuthenticationPrincipal OidcUser user) {
    return user == null ? null : UserProfileView.from(user);
  }

  /** Keycloak's self-service account console, linked from the user menu. */
  @ModelAttribute("accountConsoleUrl")
  public String accountConsoleUrl() {
    return properties.keycloak().accountConsoleUrl();
  }
}
