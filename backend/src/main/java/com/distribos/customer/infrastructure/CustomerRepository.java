package com.distribos.customer.infrastructure;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CustomerRepository extends JpaRepository<CustomerEntity, UUID> {

  Optional<CustomerEntity> findByIdAndCompanyId(UUID id, UUID companyId);

  boolean existsByCompanyIdAndCustomerCode(UUID companyId, String customerCode);

  @Query("""
      select c from CustomerEntity c
      where c.companyId = :companyId
        and (
          :term = ''
          or lower(c.name) like concat('%', :term, '%')
          or lower(c.customerCode) like concat('%', :term, '%')
          or lower(coalesce(c.phone, '')) like concat('%', :term, '%')
        )
      """)
  Page<CustomerEntity> search(UUID companyId, String term, Pageable pageable);
}
