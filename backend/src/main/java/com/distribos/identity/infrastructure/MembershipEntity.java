package com.distribos.identity.infrastructure;

import com.distribos.shared.persistence.CompanyFilter;
import com.distribos.shared.persistence.TenantEntity;
import com.distribos.shared.security.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import org.hibernate.annotations.Filter;
import org.hibernate.annotations.FilterDef;
import org.hibernate.annotations.ParamDef;

@Entity
@Table(name = "memberships")
@FilterDef(
    name = CompanyFilter.NAME,
    parameters = @ParamDef(name = CompanyFilter.PARAMETER, type = UUID.class))
@Filter(name = CompanyFilter.NAME, condition = CompanyFilter.CONDITION)
public class MembershipEntity extends TenantEntity {

  @Id
  private UUID id;

  @Column(name = "user_id")
  private UUID userId;

  @Column(nullable = false, length = 160)
  private String email;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 32)
  private Role role;

  @Column(name = "is_active", nullable = false)
  private boolean active;

  protected MembershipEntity() {
  }

  public static MembershipEntity invite(
      UUID companyId,
      String email,
      Role role,
      UserEntity user) {
    MembershipEntity membership = new MembershipEntity();
    membership.id = UUID.randomUUID();
    membership.assignTenant(companyId);
    membership.email = email;
    membership.role = role;
    membership.active = true;
    if (user != null) {
      membership.userId = user.getId();
    }
    return membership;
  }

  public void bind(UserEntity user) {
    this.userId = user.getId();
  }

  public void change(Role role, boolean active) {
    this.role = role;
    this.active = active;
  }

  public UUID getId() {
    return id;
  }

  public UUID getUserId() {
    return userId;
  }

  public String getEmail() {
    return email;
  }

  public Role getRole() {
    return role;
  }

  public boolean isActive() {
    return active;
  }
}
