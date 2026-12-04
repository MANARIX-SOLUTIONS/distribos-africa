package com.distribos.shared.security;

import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

final class LazyIssuerJwtDecoder implements JwtDecoder {

  private final String issuerUri;
  private final String jwkSetUri;
  private volatile JwtDecoder delegate;

  LazyIssuerJwtDecoder(String issuerUri, String jwkSetUri) {
    this.issuerUri = issuerUri;
    this.jwkSetUri = jwkSetUri == null || jwkSetUri.isBlank()
        ? issuerUri + "/protocol/openid-connect/certs"
        : jwkSetUri;
  }

  @Override
  public Jwt decode(String token) {
    JwtDecoder current = delegate;
    if (current == null) {
      synchronized (this) {
        current = delegate;
        if (current == null) {
          NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
          OAuth2TokenValidator<Jwt> validator =
              JwtValidators.createDefaultWithIssuer(issuerUri);
          decoder.setJwtValidator(validator);
          delegate = decoder;
          current = decoder;
        }
      }
    }
    return current.decode(token);
  }
}
