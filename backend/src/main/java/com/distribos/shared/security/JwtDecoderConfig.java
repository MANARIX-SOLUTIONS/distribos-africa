package com.distribos.shared.security;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;

@Configuration
@EnableConfigurationProperties(DistribosSecurityProperties.class)
public class JwtDecoderConfig {

  @Bean
  @Profile("!test")
  JwtDecoder jwtDecoder(DistribosSecurityProperties properties) {
    if (properties.issuerUri() == null || properties.issuerUri().isBlank()) {
      return token -> {
        throw new BadJwtException("Jeton rejeté.");
      };
    }
    return new LazyIssuerJwtDecoder(properties.issuerUri(), properties.jwkSetUri());
  }

  @Bean
  @Profile("test")
  JwtDecoder testJwtDecoder() {
    return token -> {
      throw new BadJwtException("Jeton rejeté.");
    };
  }
}
