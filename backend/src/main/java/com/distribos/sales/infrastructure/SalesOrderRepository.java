package com.distribos.sales.infrastructure;

import com.distribos.sales.domain.OrderStatus;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface SalesOrderRepository extends JpaRepository<SalesOrderEntity, UUID> {

  Optional<SalesOrderEntity> findByIdAndCompanyId(UUID id, UUID companyId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("""
      select o from SalesOrderEntity o
      where o.id = :id and o.companyId = :companyId
      """)
  Optional<SalesOrderEntity> lockByIdAndCompanyId(UUID id, UUID companyId);

  @Query("""
      select o from SalesOrderEntity o
      where o.companyId = :companyId
        and (:status is null or o.status = :status)
        and (
          :term = ''
          or lower(o.orderNumber) like concat('%', :term, '%')
        )
      """)
  Page<SalesOrderEntity> search(
      UUID companyId,
      OrderStatus status,
      String term,
      Pageable pageable);
}
