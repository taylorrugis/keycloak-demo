package com.tr.keycloakdemo.web;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import com.tr.keycloakdemo.config.MeridianProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Checks whether Keycloak is reachable before sending a browser there, so users see a helpful
 * page rather than a browser connection error when the identity service is down.
 */
@Slf4j
@Component
public class IdentityProviderStatus {

  private static final Duration TIMEOUT = Duration.ofSeconds(2);
  private static final String DISCOVERY_PATH = "/.well-known/openid-configuration";

  private final HttpClient httpClient;
  private final URI discoveryUri;

  /**
   * Creates the status check for the configured realm.
   *
   * @param properties provides the Keycloak realm URL
   */
  public IdentityProviderStatus(MeridianProperties properties) {
    this.httpClient = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
    this.discoveryUri = URI.create(properties.keycloak().realmUrl() + DISCOVERY_PATH);
  }

  /**
   * Returns whether the Keycloak realm answers its discovery endpoint.
   *
   * @return {@code true} if Keycloak responded successfully within the timeout
   */
  public boolean isAvailable() {
    final HttpRequest request = HttpRequest.newBuilder(discoveryUri).timeout(TIMEOUT).GET().build();
    try {
      final HttpResponse<Void> response =
          httpClient.send(request, HttpResponse.BodyHandlers.discarding());
      final boolean isAvailable = HttpStatus.valueOf(response.statusCode()).is2xxSuccessful();
      if (!isAvailable) {
        log.warn("Keycloak discovery returned HTTP {}", response.statusCode());
      }
      return isAvailable;
    } catch (IOException e) {
      log.warn("Keycloak is unreachable at {}: {}", discoveryUri, e.getMessage());
      return false;
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      log.warn("Interrupted while checking Keycloak availability");
      return false;
    }
  }
}
