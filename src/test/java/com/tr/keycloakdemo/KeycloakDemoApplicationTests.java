package com.tr.keycloakdemo;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class KeycloakDemoApplicationTests {

  @Test
  void contextLoadsWithoutKeycloakRunning() {
    // Passes if the application context starts: the Keycloak client is configured statically,
    // so no connection to Keycloak is needed at startup.
  }
}
