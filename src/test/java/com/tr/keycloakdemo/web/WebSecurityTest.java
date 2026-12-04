package com.tr.keycloakdemo.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.List;
import java.util.Optional;

import com.tr.keycloakdemo.TestUsers;
import com.tr.keycloakdemo.audit.AdminSummary;
import com.tr.keycloakdemo.audit.AuditLogoutHandler;
import com.tr.keycloakdemo.audit.ClientDetails;
import com.tr.keycloakdemo.audit.LoginAuditService;
import com.tr.keycloakdemo.audit.LoginAuditSuccessHandler;
import com.tr.keycloakdemo.audit.LoginEventType;
import com.tr.keycloakdemo.config.KeycloakAuthoritiesMapper;
import com.tr.keycloakdemo.config.MeridianConfig;
import com.tr.keycloakdemo.config.SecurityConfig;
import com.tr.keycloakdemo.support.ClientIpResolver;
import com.tr.keycloakdemo.support.RelativeTimeFormatter;
import com.tr.keycloakdemo.support.UserAgentDescriber;
import com.tr.keycloakdemo.token.TokenInspectorService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest
@ActiveProfiles("test")
@Import({
    MeridianConfig.class,
    SecurityConfig.class,
    KeycloakAuthoritiesMapper.class,
    LoginAuditSuccessHandler.class,
    AuditLogoutHandler.class,
    ClientIpResolver.class,
    ActivityRowMapper.class,
    RelativeTimeFormatter.class,
    UserAgentDescriber.class,
    TokenInspectorService.class,
})
class WebSecurityTest {

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private ClientRegistrationRepository clientRegistrations;

  @MockitoBean
  private LoginAuditService auditService;

  @MockitoBean
  private IdentityProviderStatus identityProviderStatus;

  @BeforeEach
  void stubAuditQueries() {
    given(auditService.findPreviousSignIn(any())).willReturn(Optional.empty());
    given(auditService.findRecentActivity(any())).willReturn(List.of());
    given(auditService.summarise()).willReturn(new AdminSummary(0, 0, 0));
    given(auditService.searchActivity(any(), any(), eq(0))).willReturn(Page.empty());
    given(auditService.listUsernames()).willReturn(List.of());
  }

  @Test
  void landingPageIsPublicAndShowsDemoAccounts() throws Exception {
    mockMvc.perform(get("/"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("Sign in with Meridian ID")))
        .andExpect(content().string(containsString("olivia.bennett")));
  }

  @Test
  void landingPageConfirmsSignOut() throws Exception {
    mockMvc.perform(get("/").param("signedOut", ""))
        .andExpect(content().string(
            containsString("You have been signed out securely.")));
  }

  @Test
  void landingPageOffersDashboardToSignedInUsers() throws Exception {
    mockMvc.perform(get("/").with(oidcLogin().oidcUser(TestUsers.daniel())))
        .andExpect(content().string(containsString("Go to your dashboard")))
        .andExpect(content().string(
            not(containsString("Demo accounts"))));
  }

  @Test
  void dashboardRedirectsAnonymousVisitorsToSignIn() throws Exception {
    mockMvc.perform(get("/dashboard"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(SecurityConfig.SIGN_IN_PATH));
  }

  @Test
  void dashboardShowsSignedInUsersProfileAndTokens() throws Exception {
    mockMvc.perform(get("/dashboard").with(oidcLogin().oidcUser(TestUsers.daniel())))
        .andExpect(status().isOk())
        .andExpect(view().name("dashboard"))
        .andExpect(content().string(containsString("Welcome, Daniel Hughes")))
        .andExpect(content().string(containsString("ID token")));
  }

  @Test
  void dashboardStillRendersWhenAccessTokenIsOpaque() throws Exception {
    // oidcLogin() issues the opaque access token "access-token", which is not a JWT.
    mockMvc.perform(get("/dashboard").with(oidcLogin().oidcUser(TestUsers.daniel())))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("isn’t a JSON Web Token")));
  }

  @Test
  void adminPageIsForbiddenForStandardUsers() throws Exception {
    mockMvc.perform(get("/admin").with(oidcLogin().oidcUser(TestUsers.daniel())))
        .andExpect(status().isForbidden());
  }

  @Test
  void adminPageIsAvailableToAdministrators() throws Exception {
    mockMvc.perform(get("/admin").with(oidcLogin().oidcUser(TestUsers.olivia())))
        .andExpect(status().isOk())
        .andExpect(view().name("admin"));
  }

  @Test
  void adminPageRejectsUnknownEventType() throws Exception {
    mockMvc.perform(get("/admin").param("type", "DROP")
            .with(oidcLogin().oidcUser(TestUsers.olivia())))
        .andExpect(status().isBadRequest());
  }

  @Test
  void adminPageRejectsNegativePage() throws Exception {
    mockMvc.perform(get("/admin").param("page", "-1")
            .with(oidcLogin().oidcUser(TestUsers.olivia())))
        .andExpect(status().isBadRequest());
  }

  @Test
  void adminPageFiltersByUserAndType() throws Exception {
    given(auditService.searchActivity("daniel.hughes", LoginEventType.LOGOUT, 0))
        .willReturn(Page.empty());

    mockMvc.perform(get("/admin").param("user", "daniel.hughes").param("type", "LOGOUT")
            .with(oidcLogin().oidcUser(TestUsers.olivia())))
        .andExpect(status().isOk());

    verify(auditService).searchActivity("daniel.hughes", LoginEventType.LOGOUT, 0);
  }

  @Test
  void h2ConsoleIsForbiddenForStandardUsers() throws Exception {
    mockMvc.perform(get("/h2-console").with(oidcLogin().oidcUser(TestUsers.daniel())))
        .andExpect(status().isForbidden());
  }

  @Test
  void signInRedirectsToKeycloakWhenAvailable() throws Exception {
    given(identityProviderStatus.isAvailable()).willReturn(true);

    mockMvc.perform(get(SecurityConfig.SIGN_IN_PATH))
        .andExpect(redirectedUrl(SecurityConfig.AUTHORIZATION_PATH));
  }

  @Test
  void signInExplainsWhenKeycloakIsUnavailable() throws Exception {
    given(identityProviderStatus.isAvailable()).willReturn(false);

    mockMvc.perform(get(SecurityConfig.SIGN_IN_PATH))
        .andExpect(status().isServiceUnavailable())
        .andExpect(view().name(SignInController.IDP_UNAVAILABLE_VIEW));
  }

  @Test
  void signInSendsSignedInUsersToDashboard() throws Exception {
    mockMvc.perform(get(SecurityConfig.SIGN_IN_PATH)
            .with(oidcLogin().oidcUser(TestUsers.daniel())))
        .andExpect(redirectedUrl(LoginAuditSuccessHandler.DEFAULT_TARGET));
  }

  @Test
  void authorizationRedirectUsesPkceAndKeycloakAuthEndpoint() throws Exception {
    final String location = mockMvc.perform(get(SecurityConfig.AUTHORIZATION_PATH))
        .andExpect(status().is3xxRedirection())
        .andReturn().getResponse().getRedirectedUrl();

    assertThat(location)
        .startsWith("http://localhost:8180/realms/demo/protocol/openid-connect/auth")
        .contains("client_id=keycloak-demo-app")
        .contains("code_challenge_method=S256");
  }

  @Test
  void signOutRecordsEventAndEndsKeycloakSession() throws Exception {
    final OidcUser daniel = TestUsers.daniel();

    final String location = mockMvc
        .perform(post("/logout").with(csrf()).with(oidcLogin()
            .clientRegistration(clientRegistrations.findByRegistrationId(SecurityConfig.REGISTRATION_ID))
            .oidcUser(daniel)))
        .andExpect(status().is3xxRedirection())
        .andReturn().getResponse().getRedirectedUrl();

    final ArgumentCaptor<ClientDetails> client = ArgumentCaptor.forClass(ClientDetails.class);
    verify(auditService).recordLogout(eq(daniel), client.capture());
    assertThat(client.getValue().ipAddress()).isEqualTo("127.0.0.1");
    assertThat(location)
        .startsWith("http://localhost:8180/realms/demo/protocol/openid-connect/logout")
        .contains("id_token_hint=")
        .contains("post_logout_redirect_uri=http://localhost/?signedOut");
  }

  @Test
  void signOutRequiresCsrfToken() throws Exception {
    mockMvc.perform(post("/logout").with(oidcLogin().oidcUser(TestUsers.daniel())))
        .andExpect(status().isForbidden());

    verify(auditService, never()).recordLogout(any(), any());
  }
}
