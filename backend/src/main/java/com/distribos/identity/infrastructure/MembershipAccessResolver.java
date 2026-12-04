package com.distribos.identity.infrastructure;

import com.distribos.shared.exception.ApiErrors;
import com.distribos.shared.tenant.AccessResolver;
import com.distribos.shared.tenant.CurrentAccess;
import com.distribos.shared.text.TextValues;
import java.util.List;
import java.util.Objects;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class MembershipAccessResolver implements AccessResolver {

  private final UserRepository users;
  private final MembershipRepository memberships;
  private final TransactionTemplate transactions;

  public MembershipAccessResolver(
      UserRepository users,
      MembershipRepository memberships,
      PlatformTransactionManager transactionManager) {
    this.users = users;
    this.memberships = memberships;
    this.transactions = new TransactionTemplate(transactionManager);
  }

  @Override
  public CurrentAccess resolve(String subject, String email, String displayName) {
    DataIntegrityViolationException conflict = null;
    for (int attempt = 0; attempt < 3; attempt++) {
      try {
        return Objects.requireNonNull(
            transactions.execute(status -> bind(subject, email, displayName)));
      } catch (DataIntegrityViolationException exception) {
        conflict = exception;
      }
    }
    throw conflict;
  }

  private CurrentAccess bind(String subject, String email, String displayName) {
    if (subject == null || subject.isBlank()) {
      throw ApiErrors.forbidden("Jeton sans sujet.");
    }
    String normalizedEmail = TextValues.email(email);
    if (normalizedEmail == null) {
      throw ApiErrors.forbidden("Le jeton ne contient pas d'adresse e-mail.");
    }
    String safeName = clip(displayName == null || displayName.isBlank()
        ? normalizedEmail
        : displayName.trim());

    UserEntity user = users.findByOidcSubject(subject).orElse(null);
    if (user != null && !user.getEmail().equals(normalizedEmail)) {
      normalizedEmail = user.getEmail();
    }
    if (user == null) {
      user = users.findByEmail(normalizedEmail).orElse(null);
      if (user != null
          && user.getOidcSubject() != null
          && !user.getOidcSubject().equals(subject)) {
        throw ApiErrors.forbidden("Aucune entreprise n'est associée à ce compte.");
      }
    }

    List<MembershipEntity> pending = memberships
        .findByEmailAndUserIdIsNullAndActiveTrue(normalizedEmail);
    if (user == null && pending.isEmpty()) {
      throw ApiErrors.forbidden("Aucune entreprise n'est associée à ce compte.");
    }
    if (user == null) {
      user = users.save(UserEntity.create(subject, normalizedEmail, safeName));
    } else if (user.getOidcSubject() == null) {
      user.bindSubject(subject);
    }
    user.rename(safeName);
    for (MembershipEntity membership : pending) {
      membership.bind(user);
    }

    List<MembershipEntity> active = memberships
        .findByUserIdAndActiveTrueOrderByCreatedAtAsc(user.getId());
    if (active.isEmpty()) {
      throw ApiErrors.forbidden("Aucune entreprise n'est associée à ce compte.");
    }
    MembershipEntity selected = select(user, active);
    if (!selected.getCompanyId().equals(user.getActiveCompanyId())) {
      user.activateCompany(selected.getCompanyId());
    }
    return new CurrentAccess(
        user.getId(),
        selected.getCompanyId(),
        selected.getRole(),
        user.getEmail(),
        user.getDisplayName());
  }

  private static MembershipEntity select(UserEntity user, List<MembershipEntity> active) {
    return active.stream()
        .filter(membership -> membership.getCompanyId().equals(user.getActiveCompanyId()))
        .findFirst()
        .orElse(active.getFirst());
  }

  private static String clip(String value) {
    return value.length() > 160 ? value.substring(0, 160) : value;
  }
}
