package com.distribos.shared.security;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

@Configuration
public class SecurityConfig {

  private final ApiSecurityProblemWriter problemWriter;
  private final List<String> allowedOrigins;

  public SecurityConfig(
      ApiSecurityProblemWriter problemWriter,
      @Value("${distribos.cors.allowed-origins:}") List<String> allowedOrigins) {
    this.problemWriter = problemWriter;
    this.allowedOrigins = allowedOrigins;
  }

  @Bean
  SecurityFilterChain securityFilterChain(
      HttpSecurity http,
      MembershipFilter membershipFilter) throws Exception {
    http
        .csrf(AbstractHttpConfigurer::disable)
        .sessionManagement(session ->
            session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .exceptionHandling(errors -> errors
            .authenticationEntryPoint(problemWriter)
            .accessDeniedHandler(problemWriter))
        .oauth2ResourceServer(oauth -> oauth
            .jwt(Customizer.withDefaults())
            .authenticationEntryPoint(problemWriter)
            .accessDeniedHandler(problemWriter))
        .addFilterAfter(membershipFilter, BearerTokenAuthenticationFilter.class)
        .authorizeHttpRequests(auth -> auth
            .requestMatchers("/actuator/health", "/actuator/health/**", "/actuator/info")
            .permitAll()
            .requestMatchers("/v3/api-docs", "/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**")
            .permitAll()
            .requestMatchers(HttpMethod.GET, "/api/v1/health")
            .permitAll()
            .anyRequest()
            .authenticated());

    if (!allowedOrigins.isEmpty()) {
      http.cors(cors -> cors.configurationSource(corsSource()));
    }
    return http.build();
  }

  private CorsConfigurationSource corsSource() {
    CorsConfiguration configuration = new CorsConfiguration();
    configuration.setAllowedOrigins(allowedOrigins);
    configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
    configuration.setAllowedHeaders(List.of("*"));
    configuration.setExposedHeaders(List.of("X-Correlation-Id"));
    return request -> configuration;
  }
}
