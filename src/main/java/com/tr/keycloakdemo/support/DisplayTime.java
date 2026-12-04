package com.tr.keycloakdemo.support;

/**
 * An instant prepared for display: shown relatively, with the absolute time as a tooltip.
 *
 * @param relative e.g. {@code "3 minutes ago"}
 * @param absolute e.g. {@code "4 Dec 2026, 14:32 GMT"}
 * @param iso ISO-8601 instant for the HTML {@code datetime} attribute
 */
public record DisplayTime(String relative, String absolute, String iso) {
}
