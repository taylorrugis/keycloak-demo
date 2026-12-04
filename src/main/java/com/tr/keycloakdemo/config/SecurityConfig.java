package com.tr.keycloakdemo.config;

import java.util.Map;

import com.tr.keycloakdemo.audit.AuditLogoutHandler;
import com.tr.keycloakdemo.audit.LoginAuditSuccessHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.client.oidc.web.logout.OidcClientInitiatedLogoutSuccessHandler;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistration.ClientSettings;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;

/**
 * Web security: OpenID Connect sign-in through Keycloak, role-based access, and single sign-out.
 */
@Configuration(proxyBeanMethods = false)
public class SecurityConfig {

  /** Registration id of the Keycloak client; appears in Spring Security's OAuth2 URLs. */
  public static final String REGISTRATION_ID = "keycloak";

  /** Application URL that starts the sign-in journey. */
  public static final String SIGN_IN_PATH = "/sign-in";

  /** Application URL shown when Keycloak reports a failed or abandoned sign-in. */
  public static final String SIGN_IN_PROBLEM_PATH = "/sign-in/problem";

  /** Spring Security URL that redirects the browser to Keycloak's login page. */
  public static final String AUTHORIZATION_PATH = "/oauth2/authorization/" + REGISTRATION_ID;

  private static final String SIGNED_OUT_TARGET = "/?signedOut";
  private static final String POST_LOGOUT_REDIRECT = "{baseUrl}" + SIGNED_OUT_TARGET;
  private static final String[] PUBLIC_PATHS = {
      "/", SIGN_IN_PATH, SIGN_IN_PATH + "/**", "/error", "/error/**",
      "/css/**", "/js/**", "/img/**", "/fonts/**", "/favicon.svg",
  };
  private static final String[] ADMIN_PATHS = {"/admin/**", "/h2-console/**"};
  private static final String H2_CONSOLE_PATH = "/h2-console/**";

  /**
   * Describes the Keycloak client explicitly instead of using OIDC discovery, so the application
   * starts even while Keycloak is still booting or unavailable.
   */
  @Bean
  public ClientRegistrationRepository clientRegistrationRepository(MeridianProperties properties) {
    final MeridianProperties.Keycloak keycloak = properties.keycloak();
    final String endpoints = keycloak.openIdConnectUrl();
    final ClientRegistration registration = ClientRegistration.withRegistrationId(REGISTRATION_ID)
        .clientName("Meridian ID")
        .clientId(keycloak.clientId())
        .clientSecret(keycloak.clientSecret())
        .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
        .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
        .redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
        .scope("openid", "profile", "email")
        .issuerUri(keycloak.realmUrl())
        .authorizationUri(endpoints + "/auth")
        .tokenUri(endpoints + "/token")
        .jwkSetUri(endpoints + "/certs")
        .userInfoUri(endpoints + "/userinfo")
        .userNameAttributeName("preferred_username")
        .providerConfigurationMetadata(Map.of("end_session_endpoint", endpoints + "/logout"))
        .clientSettings(ClientSettings.builder().requireProofKey(true).build())
        .build();
    return new InMemoryClientRegistrationRepository(registration);
  }

  /** Defines which pages are public, which need a role, and how sign-in and sign-out behave. */
  @Bean
  public SecurityFilterChain securityFilterChain(
      HttpSecurity http,
      ClientRegistrationRepository clientRegistrations,
      KeycloakAuthoritiesMapper authoritiesMapper,
      LoginAuditSuccessHandler loginAuditSuccessHandler,
      AuditLogoutHandler auditLogoutHandler) {
    final OidcClientInitiatedLogoutSuccessHandler keycloakLogout =
        new OidcClientInitiatedLogoutSuccessHandler(clientRegistrations);
    keycloakLogout.setPostLogoutRedirectUri(POST_LOGOUT_REDIRECT);
    keycloakLogout.setDefaultTargetUrl(SIGNED_OUT_TARGET);

    http
        .authorizeHttpRequests(requests -> requests
            .requestMatchers(PUBLIC_PATHS).permitAll()
            .requestMatchers(ADMIN_PATHS).hasRole("ADMIN")
            .anyRequest().authenticated())
        .oauth2Login(login -> login
            .loginPage(SIGN_IN_PATH)
            .userInfoEndpoint(userInfo -> userInfo.userAuthoritiesMapper(authoritiesMapper))
            .successHandler(loginAuditSuccessHandler)
            .failureHandler(new SimpleUrlAuthenticationFailureHandler(SIGN_IN_PROBLEM_PATH)))
        .logout(logout -> logout
            .addLogoutHandler(auditLogoutHandler)
            .logoutSuccessHandler(keycloakLogout))
        // The H2 console posts its own forms and renders in frames.
        .csrf(csrf -> csrf.ignoringRequestMatchers(H2_CONSOLE_PATH))
        .headers(headers -> headers.frameOptions(frameOptions -> frameOptions.sameOrigin()));
    return http.build();
  }
}
