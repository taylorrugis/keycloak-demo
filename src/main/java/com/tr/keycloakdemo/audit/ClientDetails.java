package com.tr.keycloakdemo.audit;

import com.tr.keycloakdemo.support.ClientIpResolver;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;

/**
 * Details of the browser that triggered an authentication event.
 *
 * @param ipAddress client IP address
 * @param userAgent raw {@code User-Agent} header
 */
public record ClientDetails(String ipAddress, String userAgent) {

  /**
   * Captures the client details of a request.
   *
   * @param request the current request
   * @param ipResolver resolves the client IP address
   * @return the request's client details
   */
  static ClientDetails from(HttpServletRequest request, ClientIpResolver ipResolver) {
    return new ClientDetails(ipResolver.resolve(request), request.getHeader(HttpHeaders.USER_AGENT));
  }
}
