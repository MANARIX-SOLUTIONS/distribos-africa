package com.distribos.inventory.infrastructure;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface StockBalanceRepository extends JpaRepository<StockBalanceEntity, UUID> {

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("""
      select b from StockBalanceEntity b
      where b.companyId = :companyId
        and b.warehouseId = :warehouseId
        and b.productId = :productId
      """)
  Optional<StockBalanceEntity> lock(UUID companyId, UUID warehouseId, UUID productId);

  @Modifying(flushAutomatically = true)
  @Query(value = """
      insert into stock_balances (
        id, company_id, warehouse_id, product_id,
        physical_qty, reserved_qty, created_at, updated_at)
      values (
        :id, :companyId, :warehouseId, :productId, 0, 0, now(), now())
      on conflict (company_id, warehouse_id, product_id) do nothing
      """, nativeQuery = true)
  void insertZero(UUID id, UUID companyId, UUID warehouseId, UUID productId);

  @Query("""
      select b from StockBalanceEntity b
      where b.companyId = :companyId
        and b.warehouseId = :warehouseId
      """)
  Page<StockBalanceEntity> search(UUID companyId, UUID warehouseId, Pageable pageable);
}
