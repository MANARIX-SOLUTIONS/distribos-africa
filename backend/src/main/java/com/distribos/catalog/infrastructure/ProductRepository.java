package com.distribos.catalog.infrastructure;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ProductRepository extends JpaRepository<ProductEntity, UUID> {

  Optional<ProductEntity> findByIdAndCompanyId(UUID id, UUID companyId);

  boolean existsByCompanyIdAndSku(UUID companyId, String sku);

  @Query("""
      select p from ProductEntity p
      where p.companyId = :companyId
        and (
          :term = ''
          or lower(p.name) like concat('%', :term, '%')
          or lower(p.sku) like concat('%', :term, '%')
        )
      """)
  Page<ProductEntity> search(UUID companyId, String term, Pageable pageable);
}
