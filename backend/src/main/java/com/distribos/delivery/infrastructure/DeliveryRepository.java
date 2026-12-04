package com.distribos.delivery.infrastructure;

import com.distribos.delivery.domain.DeliveryStatus;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface DeliveryRepository extends JpaRepository<DeliveryEntity, UUID> {

  Optional<DeliveryEntity> findByIdAndCompanyId(UUID id, UUID companyId);

  @Query("""
      select d from DeliveryEntity d
      where d.companyId = :companyId
        and (:status is null or d.status = :status)
        and (:orderId is null or d.orderId = :orderId)
        and (:driverUserId is null or d.assignedDriverUserId = :driverUserId)
        and (
          :term = ''
          or lower(d.deliveryNumber) like concat('%', :term, '%')
        )
      """)
  Page<DeliveryEntity> search(
      UUID companyId,
      DeliveryStatus status,
      UUID orderId,
      UUID driverUserId,
      String term,
      Pageable pageable);

  List<DeliveryEntity> findByCompanyIdAndOrderIdAndStatusIn(
      UUID companyId,
      UUID orderId,
      Collection<DeliveryStatus> statuses);

  long countByCompanyIdAndOrderIdAndStatus(
      UUID companyId,
      UUID orderId,
      DeliveryStatus status);
}