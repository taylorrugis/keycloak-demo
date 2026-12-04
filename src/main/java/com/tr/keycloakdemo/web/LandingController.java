package com.tr.keycloakdemo.web;

import com.tr.keycloakdemo.config.MeridianProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** The public landing page. */
@Controller
@RequiredArgsConstructor
public class LandingController {

  private final MeridianProperties properties;

  /**
   * Shows the landing page.
   *
   * @param signedOut present when Keycloak has just redirected back after sign-out
   * @param model view model
   * @return the landing view
   */
  @GetMapping("/")
  public String landing(@RequestParam(required = false) String signedOut, Model model) {
    final MeridianProperties.Demo demo = properties.demo();
    final boolean showDemoCredentials =
        demo.showCredentials() && demo.password() != null && !demo.password().isBlank();
    model.addAttribute("signedOut", signedOut != null);
    model.addAttribute("showDemoCredentials", showDemoCredentials);
    if (showDemoCredentials) {
      model.addAttribute("demoAccounts", demo.accounts());
      model.addAttribute("demoPassword", demo.password());
    }
    return "index";
  }
}
