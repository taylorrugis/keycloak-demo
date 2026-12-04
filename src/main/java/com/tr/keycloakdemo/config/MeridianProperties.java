package com.tr.keycloakdemo.config;

import java.time.ZoneId;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/**
 * Application settings bound from the {@code meridian.*} properties.
 *
 * @param timeZone zone used to display dates and times to users
 * @param keycloak connection details for the Keycloak realm
 * @param demo presenter conveniences shown on the landing page
 */
@Validated
@ConfigurationProperties("meridian")
public record MeridianProperties(
    @NotNull ZoneId timeZone,
    @Valid @NotNull Keycloak keycloak,
    @Valid @NotNull Demo demo) {

  /**
   * Keycloak realm and client settings.
   *
   * @param baseUrl Keycloak server URL as seen by both the browser and the application
   * @param realm realm name
   * @param clientId OpenID Connect client identifier
   * @param clientSecret OpenID Connect client secret
   */
  public record Keycloak(
      @NotBlank String baseUrl,
      @NotBlank String realm,
      @NotBlank String clientId,
      @NotBlank String clientSecret) {

    /** Returns the realm's issuer URL, for example {@code http://localhost:8180/realms/demo}. */
    public String realmUrl() {
      return baseUrl + "/realms/" + realm;
    }

    /** Returns the base URL of the realm's OpenID Connect endpoints. */
    public String openIdConnectUrl() {
      return realmUrl() + "/protocol/openid-connect";
    }

    /** Returns the self-service account console URL for signed-in users. */
    public String accountConsoleUrl() {
      return realmUrl() + "/account";
    }

    /** Returns the Keycloak administration console URL, opened on this realm. */
    public String adminConsoleUrl() {
      return baseUrl + "/admin/master/console/#/" + realm;
    }
  }

  /**
   * Demo accounts advertised on the landing page so the presenter never has to recall them.
   *
   * @param showCredentials whether the landing page shows the demo credentials panel
   * @param password shared password of the seeded demo accounts
   * @param accounts seeded demo accounts
   */
  public record Demo(
      @DefaultValue("false") boolean showCredentials,
      String password,
      @Valid @DefaultValue List<DemoAccount> accounts) {
  }

  /**
   * A seeded demo account.
   *
   * @param username Keycloak username
   * @param description short description of the persona, such as its roles
   */
  public record DemoAccount(@NotBlank String username, @NotBlank String description) {
  }
}
