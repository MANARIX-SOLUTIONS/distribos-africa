package com.distribos.shared.exception;

import org.springframework.http.HttpStatus;

public final class ApiErrors {

  private ApiErrors() {
  }

  public static ApiException notFound() {
    return new ApiException(
        HttpStatus.NOT_FOUND,
        "RESOURCE_NOT_FOUND",
        "La ressource demandée est introuvable.");
  }

  public static ApiException forbidden(String detail) {
    return new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", detail);
  }

  public static ApiException conflict(String detail) {
    return new ApiException(HttpStatus.CONFLICT, "CONFLICT", detail);
  }

  public static ApiException versionConflict() {
    return new ApiException(
        HttpStatus.CONFLICT,
        "RESOURCE_VERSION_CONFLICT",
        "La fiche a été modifiée. Rechargez-la avant de continuer.");
  }

  public static ApiException validation(String detail) {
    return new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", detail);
  }

  public static ApiException orderQuantityExceeded() {
    return new ApiException(
        HttpStatus.CONFLICT,
        "ORDER_QUANTITY_EXCEEDED",
        "Quantité livrée supérieure au reliquat commandé.");
  }
}
