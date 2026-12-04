package com.tr.keycloakdemo.token;

/** Thrown when a string cannot be decoded as a JSON Web Token. */
public class InvalidTokenFormatException extends IllegalArgumentException {

  /**
   * Creates the exception.
   *
   * @param message what was wrong with the token
   * @param cause underlying decoding failure, may be {@code null}
   */
  public InvalidTokenFormatException(String message, Throwable cause) {
    super(message, cause);
  }
}
