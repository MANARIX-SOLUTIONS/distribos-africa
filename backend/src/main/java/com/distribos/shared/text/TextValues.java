package com.distribos.shared.text;

import java.util.Locale;

public final class TextValues {

  private TextValues() {
  }

  public static String optional(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    return value.trim();
  }

  public static String email(String value) {
    String normalized = optional(value);
    if (normalized == null) {
      return null;
    }
    return normalized.toLowerCase(Locale.ROOT);
  }

  public static String code(String value) {
    return value.trim().toUpperCase(Locale.ROOT);
  }
}
