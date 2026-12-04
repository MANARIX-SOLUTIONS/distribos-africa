package com.distribos.shared.tenant;

import com.distribos.shared.security.Role;
import java.util.UUID;

public record CurrentAccess(
    UUID userId,
    UUID companyId,
    Role role,
    String email,
    String displayName) {
}
