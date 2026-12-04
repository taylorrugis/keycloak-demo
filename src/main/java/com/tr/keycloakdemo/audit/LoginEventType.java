package com.tr.keycloakdemo.audit;

/** Kinds of authentication event recorded in the audit trail. */
public enum LoginEventType {

  /** The user completed sign-in through Keycloak. */
  LOGIN("Signed in"),

  /** The user signed out of the portal and Keycloak. */
  LOGOUT("Signed out");

  private final String label;

  LoginEventType(String label) {
    this.label = label;
  }

  /** Returns the user-facing description of the event. */
  public String getLabel() {
    return label;
  }
}
