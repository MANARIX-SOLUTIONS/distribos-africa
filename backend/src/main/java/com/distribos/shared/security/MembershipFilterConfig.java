package com.distribos.shared.security;

import com.distribos.shared.tenant.AccessResolver;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MembershipFilterConfig {

  @Bean
  MembershipFilter membershipFilter(
      AccessResolver accessResolver,
      ObjectMapper objectMapper) {
    return new MembershipFilter(accessResolver, objectMapper);
  }

  @Bean
  FilterRegistrationBean<MembershipFilter> membershipFilterRegistration(
      MembershipFilter filter) {
    FilterRegistrationBean<MembershipFilter> registration =
        new FilterRegistrationBean<>(filter);
    registration.setEnabled(false);
    return registration;
  }
}
