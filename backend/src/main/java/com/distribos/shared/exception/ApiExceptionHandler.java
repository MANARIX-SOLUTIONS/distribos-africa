package com.distribos.shared.exception;

import com.distribos.shared.api.ApiFieldError;
import com.distribos.shared.api.ApiProblem;
import com.distribos.shared.web.CorrelationIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class ApiExceptionHandler {

  public static final MediaType PROBLEM_JSON =
      MediaType.valueOf("application/problem+json");

  private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);
  private static final String TYPE_BASE = "https://api.distribos.africa/problems/";

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ApiProblem> validation(
      MethodArgumentNotValidException exception,
      HttpServletRequest request) {
    List<ApiFieldError> errors = exception.getBindingResult()
        .getFieldErrors()
        .stream()
        .map(error -> new ApiFieldError(
            error.getField(),
            "VALIDATION_ERROR",
            error.getDefaultMessage() == null
                ? "Valeur invalide."
                : error.getDefaultMessage()))
        .toList();
    return problem(
        HttpStatus.BAD_REQUEST,
        "VALIDATION_ERROR",
        "Validation error",
        "La requête est invalide.",
        request,
        errors);
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<ApiProblem> unreadable(
      HttpMessageNotReadableException exception,
      HttpServletRequest request) {
    return problem(
        HttpStatus.BAD_REQUEST,
        "VALIDATION_ERROR",
        "Validation error",
        "Le corps de la requête est illisible.",
        request,
        null);
  }

  @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
  public ResponseEntity<ApiProblem> stale(
      ObjectOptimisticLockingFailureException exception,
      HttpServletRequest request) {
    return problem(
        HttpStatus.CONFLICT,
        "RESOURCE_VERSION_CONFLICT",
        "Conflict",
        "La fiche a été modifiée. Rechargez-la avant de continuer.",
        request,
        null);
  }

  @ExceptionHandler(DataIntegrityViolationException.class)
  public ResponseEntity<ApiProblem> conflict(
      DataIntegrityViolationException exception,
      HttpServletRequest request) {
    log.warn("Integrity conflict trace={}", traceId());
    return problem(
        HttpStatus.CONFLICT,
        "CONFLICT",
        "Conflict",
        "Cette donnée existe déjà.",
        request,
        null);
  }

  @ExceptionHandler(ApiException.class)
  public ResponseEntity<ApiProblem> api(
      ApiException exception,
      HttpServletRequest request) {
    return problem(
        exception.getStatus(),
        exception.getCode(),
        title(exception.getStatus()),
        exception.getMessage(),
        request,
        null);
  }

  @ExceptionHandler(NoResourceFoundException.class)
  public ResponseEntity<ApiProblem> missing(
      NoResourceFoundException exception,
      HttpServletRequest request) {
    return problem(
        HttpStatus.NOT_FOUND,
        "RESOURCE_NOT_FOUND",
        "Not found",
        "La ressource demandée est introuvable.",
        request,
        null);
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ApiProblem> unexpected(
      Exception exception,
      HttpServletRequest request) {
    log.error("Unhandled error trace={}", traceId(), exception);
    return problem(
        HttpStatus.INTERNAL_SERVER_ERROR,
        "INTERNAL_ERROR",
        "Internal error",
        "Une erreur inattendue s'est produite.",
        request,
        null);
  }

  public static ResponseEntity<ApiProblem> problem(
      HttpStatus status,
      String code,
      String title,
      String detail,
      HttpServletRequest request,
      List<ApiFieldError> errors) {
    ApiProblem body = new ApiProblem(
        TYPE_BASE + code.toLowerCase().replace('_', '-'),
        title,
        status.value(),
        code,
        detail,
        request.getRequestURI(),
        traceId(),
        errors);
    return ResponseEntity.status(status)
        .contentType(PROBLEM_JSON)
        .body(body);
  }

  private static String title(HttpStatus status) {
    return switch (status) {
      case UNAUTHORIZED -> "Unauthenticated";
      case FORBIDDEN -> "Forbidden";
      case NOT_FOUND -> "Not found";
      case CONFLICT -> "Conflict";
      default -> status.getReasonPhrase();
    };
  }

  private static String traceId() {
    String traceId = MDC.get(CorrelationIdFilter.MDC_KEY);
    return traceId == null ? "" : traceId;
  }
}
