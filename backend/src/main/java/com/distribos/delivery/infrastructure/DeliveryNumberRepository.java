package com.distribos.delivery.infrastructure;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface DeliveryNumberRepository extends JpaRepository<DeliveryNumberEntity, UUID> {

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("""
      select n from DeliveryNumberEntity n
      where n.companyId = :companyId and n.year = :year
      """)
  Optional<DeliveryNumberEntity> lock(UUID companyId, int year);

  @Modifying(flushAutomatically = true)
  @Query(value = """
      insert into delivery_numbers (
        id, company_id, year, last_value, created_at, updated_at)
      values (:id, :companyId, :year, 0, now(), now())
      on conflict (company_id, year) do nothing
      """, nativeQuery = true)
  void insertZero(UUID id, UUID companyId, int year);
}
