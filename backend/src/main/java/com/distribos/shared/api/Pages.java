package com.distribos.shared.api;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public final class Pages {

  private Pages() {
  }

  public static Pageable request(int page, int size) {
    int safePage = Math.max(page, 0);
    int safeSize = Math.min(100, Math.max(size, 1));
    return PageRequest.of(
        safePage,
        safeSize,
        Sort.by(Sort.Direction.DESC, "createdAt"));
  }

  public static <T> PageResponse<T> of(Page<T> page) {
    return new PageResponse<>(
        page.getContent(),
        page.getNumber(),
        page.getSize(),
        page.getTotalElements(),
        page.getTotalPages());
  }

  public static String term(String query) {
    if (query == null) {
      return "";
    }
    String trimmed = query.trim().toLowerCase();
    return trimmed.length() > 80 ? trimmed.substring(0, 80) : trimmed;
  }
}
