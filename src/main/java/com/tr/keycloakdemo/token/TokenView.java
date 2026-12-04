package com.tr.keycloakdemo.token;

import java.util.List;

/**
 * A decoded JSON Web Token, prepared for the token inspector.
 *
 * @param raw the encoded token exactly as issued
 * @param algorithm signing algorithm from the header, e.g. {@code RS256}
 * @param claims payload claims with friendly labels
 * @param headerJson pretty-printed header
 * @param payloadJson pretty-printed payload
 */
public record TokenView(
    String raw,
    String algorithm,
    List<TokenClaimView> claims,
    String headerJson,
    String payloadJson) {
}
