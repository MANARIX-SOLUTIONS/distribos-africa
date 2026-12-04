package com.distribos.shared.tenant;

import com.distribos.shared.exception.ApiErrors;
import java.util.Optional;

public final class AccessContext {

  private static final ThreadLocal<CurrentAccess> CURRENT = new ThreadLocal<>();

  private AccessContext() {
  }

  public static void set(CurrentAccess access) {
    CURRENT.set(access);
  }

  public static Optional<CurrentAccess> current() {
    return Optional.ofNullable(CURRENT.get());
  }

  public static CurrentAccess require() {
    return current().orElseThrow(() ->
        ApiErrors.forbidden("Contexte entreprise absent."));
  }

  public static void clear() {
    CURRENT.remove();
  }
}
