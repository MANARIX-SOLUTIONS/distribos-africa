package com.distribos.shared.security;

import com.distribos.shared.api.ApiProblem;
import com.distribos.shared.exception.ApiExceptionHandler;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

@Component
public class ApiSecurityProblemWriter
    implements AuthenticationEntryPoint, AccessDeniedHandler {

  private final ObjectMapper objectMapper;

  public ApiSecurityProblemWriter(ObjectMapper objectMapper) {
    this.objectMapper = objectMapper;
  }

  @Override
  public void commence(
      HttpServletRequest request,
      HttpServletResponse response,
      AuthenticationException authException) throws IOException {
    write(
        request,
        response,
        HttpStatus.UNAUTHORIZED,
        "UNAUTHENTICATED",
        "Unauthenticated",
        "Authentification requise.");
  }

  @Override
  public void handle(
      HttpServletRequest request,
      HttpServletResponse response,
      AccessDeniedException accessDeniedException) throws IOException {
    write(
        request,
        response,
        HttpStatus.FORBIDDEN,
        "FORBIDDEN",
        "Forbidden",
        "Permission insuffisante.");
  }

  private void write(
      HttpServletRequest request,
      HttpServletResponse response,
      HttpStatus status,
      String code,
      String title,
      String detail) throws IOException {
    var entity = ApiExceptionHandler.problem(
        status, code, title, detail, request, null);
    ApiProblem body = entity.getBody();
    response.setStatus(status.value());
    response.setContentType(ApiExceptionHandler.PROBLEM_JSON.toString());
    objectMapper.writeValue(response.getOutputStream(), body);
  }
}
