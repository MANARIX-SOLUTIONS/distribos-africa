package com.distribos.shared.web;

import com.distribos.shared.tenant.AccessContext;
import com.distribos.shared.tenant.TenantContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdFilter extends OncePerRequestFilter {

  public static final String HEADER = "X-Correlation-Id";
  public static final String MDC_KEY = "traceId";

  private static final Pattern SAFE = Pattern.compile("^[A-Za-z0-9\\-]{1,64}$");

  @Override
  protected void doFilterInternal(
      HttpServletRequest request,
      HttpServletResponse response,
      FilterChain filterChain) throws ServletException, IOException {
    String traceId = resolve(request.getHeader(HEADER));
    MDC.put(MDC_KEY, traceId);
    response.setHeader(HEADER, traceId);
    try {
      filterChain.doFilter(request, response);
    } finally {
      AccessContext.clear();
      TenantContext.clear();
      MDC.remove(MDC_KEY);
    }
  }

  private static String resolve(String header) {
    if (header != null && SAFE.matcher(header).matches()) {
      return header;
    }
    return UUID.randomUUID().toString();
  }
}
