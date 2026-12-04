package com.distribos.catalog.infrastructure;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductUnitRepository extends JpaRepository<ProductUnitEntity, UUID> {

  Optional<ProductUnitEntity> findByIdAndCompanyId(UUID id, UUID companyId);
}
