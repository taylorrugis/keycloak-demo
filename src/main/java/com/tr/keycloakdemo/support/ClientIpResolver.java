package com.tr.keycloakdemo.support;

import java.util.Set;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

/**
 * Determines the client IP address of a request for the sign-in audit trail.
 *
 * <p>Uses the servlet remote address only. If the app is placed behind a proxy, enable
 * {@code server.forward-headers-strategy} so the container resolves trusted forwarded headers;
 * raw {@code X-Forwarded-For} headers are not read here because clients can forge them.
 */
@Component
public class ClientIpResolver {

  /** Canonical form used for all loopback addresses so local demos read consistently. */
  static final String LOOPBACK = "127.0.0.1";

  private static final Set<String> LOOPBACK_ADDRESSES =
      Set.of("127.0.0.1", "::1", "0:0:0:0:0:0:0:1");

  /**
   * Returns the client IP address of a request.
   *
   * @param request the current request
   * @return the client address, with IPv6 loopback normalised to {@code 127.0.0.1}
   */
  public String resolve(HttpServletRequest request) {
    final String address = request.getRemoteAddr();
    if (address == null) {
      return null;
    }
    return LOOPBACK_ADDRESSES.contains(address) ? LOOPBACK : address;
  }
}
