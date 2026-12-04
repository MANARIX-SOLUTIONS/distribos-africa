package com.distribos.identity.infrastructure;

import com.distribos.shared.persistence.TimestampedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "users")
public class UserEntity extends TimestampedEntity {

  @Id
  private UUID id;

  @Column(name = "oidc_subject", length = 128)
  private String oidcSubject;

  @Column(nullable = false, length = 160)
  private String email;

  @Column(name = "display_name", nullable = false, length = 160)
  private String displayName;

  @Column(name = "active_company_id")
  private UUID activeCompanyId;

  protected UserEntity() {
  }

  public static UserEntity create(String subject, String email, String displayName) {
    UserEntity user = new UserEntity();
    user.id = UUID.randomUUID();
    user.oidcSubject = subject;
    user.email = email;
    user.displayName = displayName;
    return user;
  }

  public void bindSubject(String subject) {
    this.oidcSubject = subject;
  }

  public void rename(String displayName) {
    this.displayName = displayName;
  }

  public void activateCompany(UUID companyId) {
    this.activeCompanyId = companyId;
  }

  public UUID getId() {
    return id;
  }

  public String getOidcSubject() {
    return oidcSubject;
  }

  public String getEmail() {
    return email;
  }

  public String getDisplayName() {
    return displayName;
  }

  public UUID getActiveCompanyId() {
    return activeCompanyId;
  }
}
