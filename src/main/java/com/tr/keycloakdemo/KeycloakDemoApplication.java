package com.tr.keycloakdemo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for the Meridian Identity Portal, a Spring Boot demonstration of OpenID Connect
 * authentication against Keycloak.
 */
@SpringBootApplication
public class KeycloakDemoApplication {

  /**
   * Starts the application.
   *
   * @param args command-line arguments passed to Spring Boot
   */
  public static void main(String[] args) {
    SpringApplication.run(KeycloakDemoApplication.class, args);
  }
}
