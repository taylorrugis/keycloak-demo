package com.tr.keycloakdemo.support;

import java.util.List;

import org.springframework.stereotype.Component;

/**
 * Summarises a browser {@code User-Agent} header as a short phrase such as
 * {@code "Chrome on Windows"}.
 *
 * <p>This deliberately recognises only the common browsers and platforms; it is for display, not
 * for security decisions.
 */
@Component
public class UserAgentDescriber {

  static final String UNKNOWN_DEVICE = "Unknown device";
  static final String UNKNOWN_BROWSER = "Unknown browser";

  /** Ordered so that more specific tokens win, e.g. Edge before Chrome before Safari. */
  private static final List<Signature> BROWSERS = List.of(
      new Signature("Edg/", "Edge"),
      new Signature("OPR/", "Opera"),
      new Signature("Firefox/", "Firefox"),
      new Signature("FxiOS/", "Firefox"),
      new Signature("CriOS/", "Chrome"),
      new Signature("Chrome/", "Chrome"),
      new Signature("Safari/", "Safari"));

  private static final List<Signature> PLATFORMS = List.of(
      new Signature("Windows", "Windows"),
      new Signature("iPhone", "iOS"),
      new Signature("iPad", "iPadOS"),
      new Signature("Mac OS X", "macOS"),
      new Signature("CrOS", "ChromeOS"),
      new Signature("Android", "Android"),
      new Signature("Linux", "Linux"));

  /**
   * Describes the browser and platform in a user agent string.
   *
   * @param userAgent raw {@code User-Agent} header, possibly {@code null}
   * @return a phrase like {@code "Firefox on macOS"}, or {@code "Unknown device"}
   */
  public String describe(String userAgent) {
    if (userAgent == null || userAgent.isBlank()) {
      return UNKNOWN_DEVICE;
    }
    final String browser = findName(BROWSERS, userAgent);
    final String platform = findName(PLATFORMS, userAgent);
    if (browser == null && platform == null) {
      return UNKNOWN_DEVICE;
    }
    if (platform == null) {
      return browser;
    }
    return (browser == null ? UNKNOWN_BROWSER : browser) + " on " + platform;
  }

  private static String findName(List<Signature> signatures, String userAgent) {
    return signatures.stream()
        .filter(signature -> userAgent.contains(signature.token()))
        .map(Signature::name)
        .findFirst()
        .orElse(null);
  }

  private record Signature(String token, String name) {
  }
}
