package com.distribos.shared.security;

import com.distribos.shared.api.ApiProblem;
import com.distribos.shared.exception.ApiException;
import com.distribos.shared.exception.ApiExceptionHandler;
import com.distribos.shared.tenant.AccessContext;
import com.distribos.shared.tenant.AccessResolver;
import com.distribos.shared.tenant.CurrentAccess;
import com.distribos.shared.tenant.TenantContext;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

public class MembershipFilter extends OncePerRequestFilter {

  private static final Logger log = LoggerFactory.getLogger(MembershipFilter.class);

  private final AccessResolver accessResolver;
  private final ObjectMapper objectMapper;

  public MembershipFilter(AccessResolver accessResolver, ObjectMapper objectMapper) {
    this.accessResolver = accessResolver;
    this.objectMapper = objectMapper;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request,
      HttpServletResponse response,
      FilterChain filterChain) throws ServletException, IOException {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    if (!(authentication instanceof JwtAuthenticationToken jwtAuthentication)) {
      filterChain.doFilter(request, response);
      return;
    }
    Jwt jwt = jwtAuthentication.getToken();
    try {
      CurrentAccess access = accessResolver.resolve(
          jwt.getSubject(),
          jwt.getClaimAsString("email"),
          displayName(jwt));
      AccessContext.set(access);
      TenantContext.setCompanyId(access.companyId());
      filterChain.doFilter(request, response);
    } catch (ApiException exception) {
      writeProblem(
          request,
          response,
          HttpStatus.FORBIDDEN,
          "FORBIDDEN",
          "Forbidden",
          exception.getMessage());
    } catch (RuntimeException exception) {
      log.error("Membership resolution failed", exception);
      if (!response.isCommitted()) {
        writeProblem(
            request,
            response,
            HttpStatus.INTERNAL_SERVER_ERROR,
            "INTERNAL_ERROR",
            "Internal server error",
            "La requête n'a pas pu être traitée.");
      }
    } finally {
      AccessContext.clear();
      TenantContext.clear();
    }
  }

  private void writeProblem(
      HttpServletRequest request,
      HttpServletResponse response,
      HttpStatus status,
      String code,
      String title,
      String detail) throws IOException {
    var entity = ApiExceptionHandler.problem(
        status,
        code,
        title,
        detail,
        request,
        null);
    ApiProblem body = entity.getBody();
    response.setStatus(status.value());
    response.setContentType(ApiExceptionHandler.PROBLEM_JSON.toString());
    objectMapper.writeValue(response.getOutputStream(), body);
  }

  private static String displayName(Jwt jwt) {
    String name = jwt.getClaimAsString("name");
    if (name != null && !name.isBlank()) {
      return name.trim();
    }
    String given = jwt.getClaimAsString("given_name");
    String family = jwt.getClaimAsString("family_name");
    String combined = ((given == null ? "" : given) + " " + (family == null ? "" : family)).trim();
    return combined.isBlank() ? null : combined;
  }
}
