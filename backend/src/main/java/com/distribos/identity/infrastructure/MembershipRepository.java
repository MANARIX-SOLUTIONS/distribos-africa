package com.distribos.identity.infrastructure;

import com.distribos.shared.security.Role;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface MembershipRepository extends JpaRepository<MembershipEntity, UUID> {

  List<MembershipEntity> findByEmailAndUserIdIsNullAndActiveTrue(String email);

  List<MembershipEntity> findByUserIdAndActiveTrueOrderByCreatedAtAsc(UUID userId);

  Optional<MembershipEntity> findByUserIdAndCompanyIdAndActiveTrue(
      UUID userId,
      UUID companyId);

  Optional<MembershipEntity> findByIdAndCompanyId(UUID id, UUID companyId);

  boolean existsByCompanyIdAndEmail(UUID companyId, String email);

  long countByCompanyIdAndRoleAndActiveTrue(UUID companyId, Role role);

  @Query("""
      select m from MembershipEntity m
      where m.companyId = :companyId
        and (
          :term = ''
          or lower(m.email) like concat('%', :term, '%')
        )
      """)
  Page<MembershipEntity> search(UUID companyId, String term, Pageable pageable);
}
