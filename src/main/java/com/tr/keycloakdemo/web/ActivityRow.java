package com.tr.keycloakdemo.web;

import com.tr.keycloakdemo.support.DisplayTime;

/**
 * One audit event, prepared for an activity table.
 *
 * @param eventType lower-case event type, used for styling
 * @param eventLabel user-facing event description
 * @param time when the event happened
 * @param device browser and platform, e.g. {@code "Chrome on Windows"}
 * @param ipAddress client IP address
 * @param username Keycloak username
 * @param email email address at the time of the event
 */
public record ActivityRow(
    String eventType,
    String eventLabel,
    DisplayTime time,
    String device,
    String ipAddress,
    String username,
    String email) {
}
