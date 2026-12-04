package com.distribos.identity.api;

import com.distribos.shared.security.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

public final class IdentityPayloads {

  private IdentityPayloads() {
  }

  public record MeResponse(
      UUID id,
      String email,
      String displayName,
      String role,
      CompanyView activeCompany,
      List<CompanyMembershipView> companies) {
  }

  public record CompanyView(
      UUID id,
      String tradeName,
      String currencyCode,
      String timeZone) {
  }

  public record CompanyMembershipView(
      UUID id,
      String tradeName,
      String role) {
  }

  public record PermissionsResponse(String role, List<String> permissions) {
  }

  public record ActiveCompanyRequest(@NotNull UUID companyId) {
  }

  public record MembershipResponse(
      UUID id,
      UUID userId,
      String email,
      String displayName,
      String role,
      boolean isActive,
      boolean pending) {
  }

  public record DriverResponse(
      UUID userId,
      String email,
      String displayName) {
  }

  public record InviteUserRequest(
      @NotBlank @Email @Size(max = 160) String email,
      @NotNull Role role) {
  }

  public record UpdateMembershipRequest(
      @NotNull Role role,
      @NotNull Boolean isActive) {
  }
}
