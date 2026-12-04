package com.tr.keycloakdemo.config;

import java.time.Clock;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Core application beans shared by the web, audit and token features. */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(MeridianProperties.class)
public class MeridianConfig {

  /** Clock in the configured display time zone; injected so that time logic is testable. */
  @Bean
  public Clock clock(MeridianProperties properties) {
    return Clock.system(properties.timeZone());
  }
}
