package com.distribos.shared.api;

import java.util.List;

public record ApiProblem(
    String type,
    String title,
    int status,
    String code,
    String detail,
    String instance,
    String traceId,
    List<ApiFieldError> errors) {
}
