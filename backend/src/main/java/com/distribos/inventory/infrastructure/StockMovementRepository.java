package com.distribos.inventory.infrastructure;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface StockMovementRepository extends JpaRepository<StockMovementEntity, UUID> {

  @Query("""
      select m from StockMovementEntity m
      where m.companyId = :companyId
        and (:warehouseId is null or m.warehouseId = :warehouseId)
        and (:productId is null or m.productId = :productId)
      """)
  Page<StockMovementEntity> search(
      UUID companyId,
      UUID warehouseId,
      UUID productId,
      Pageable pageable);
}
