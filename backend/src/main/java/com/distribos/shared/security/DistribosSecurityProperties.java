package com.distribos.shared.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "distribos.security")
public record DistribosSecurityProperties(String issuerUri, String jwkSetUri) {
}
