package com.distribos.organization.infrastructure;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface WarehouseRepository extends JpaRepository<WarehouseEntity, UUID> {

  Optional<WarehouseEntity> findByIdAndCompanyId(UUID id, UUID companyId);

  boolean existsByCompanyIdAndCode(UUID companyId, String code);

  @Query("""
      select w from WarehouseEntity w
      where w.companyId = :companyId
        and (
          :term = ''
          or lower(w.name) like concat('%', :term, '%')
          or lower(w.code) like concat('%', :term, '%')
        )
      """)
  Page<WarehouseEntity> search(UUID companyId, String term, Pageable pageable);
}
