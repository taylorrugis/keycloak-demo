package com.tr.keycloakdemo.token;

/**
 * One claim of a decoded token, prepared for display.
 *
 * @param name claim name as it appears in the token, e.g. {@code exp}
 * @param label friendly label, e.g. {@code Expires}
 * @param value display value, e.g. {@code 4 Dec 2026, 14:37 GMT}
 * @param hint optional secondary text, e.g. {@code in 5 minutes}; may be {@code null}
 */
public record TokenClaimView(String name, String label, String value, String hint) {
}
