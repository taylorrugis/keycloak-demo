package com.tr.keycloakdemo.audit;

/**
 * Headline figures for the administration page.
 *
 * @param uniqueUsers number of distinct users with recorded activity
 * @param signInsToday sign-ins since midnight in the display time zone
 * @param signInsLastSevenDays sign-ins in the last seven days
 */
public record AdminSummary(long uniqueUsers, long signInsToday, long signInsLastSevenDays) {
}
