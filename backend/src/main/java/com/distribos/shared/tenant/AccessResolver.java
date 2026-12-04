package com.distribos.shared.tenant;

public interface AccessResolver {

  CurrentAccess resolve(String subject, String email, String displayName);
}
