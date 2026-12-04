package com.tr.keycloakdemo.support;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;

class UserAgentDescriberTest {

  private final UserAgentDescriber describer = new UserAgentDescriber();

  @ParameterizedTest
  @CsvSource(delimiter = '|', value = {
      "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) "
          + "Chrome/131.0.0.0 Safari/537.36 | Chrome on Windows",
      "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) "
          + "Chrome/131.0.0.0 Safari/537.36 Edg/131.0.0.0 | Edge on Windows",
      "Mozilla/5.0 (Macintosh; Intel Mac OS X 14_5) AppleWebKit/605.1.15 (KHTML, like Gecko) "
          + "Version/17.5 Safari/605.1.15 | Safari on macOS",
      "Mozilla/5.0 (Macintosh; Intel Mac OS X 14.5; rv:133.0) Gecko/20100101 "
          + "Firefox/133.0 | Firefox on macOS",
      "Mozilla/5.0 (iPhone; CPU iPhone OS 18_1 like Mac OS X) AppleWebKit/605.1.15 "
          + "(KHTML, like Gecko) Version/18.1 Mobile/15E148 Safari/604.1 | Safari on iOS",
      "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) "
          + "Chrome/131.0.0.0 Mobile Safari/537.36 | Chrome on Android",
      "Mozilla/5.0 (X11; Linux x86_64; rv:133.0) Gecko/20100101 Firefox/133.0 | Firefox on Linux",
  })
  void describesCommonBrowsersAndPlatforms(String userAgent, String expected) {
    assertThat(describer.describe(userAgent)).isEqualTo(expected);
  }

  @ParameterizedTest
  @NullAndEmptySource
  void describesMissingUserAgentAsUnknownDevice(String userAgent) {
    assertThat(describer.describe(userAgent)).isEqualTo(UserAgentDescriber.UNKNOWN_DEVICE);
  }

  @ParameterizedTest
  @CsvSource(delimiter = '|', value = {
      "curl/8.9.1 | Unknown device",
      "SomeAgent (Windows NT 10.0) | Unknown browser on Windows",
  })
  void fallsBackWhenBrowserOrPlatformIsUnrecognised(String userAgent, String expected) {
    assertThat(describer.describe(userAgent)).isEqualTo(expected);
  }
}
