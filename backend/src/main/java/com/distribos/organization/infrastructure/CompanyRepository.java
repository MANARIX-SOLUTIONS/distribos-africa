package com.distribos.organization.infrastructure;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompanyRepository extends JpaRepository<CompanyEntity, UUID> {

  List<CompanyEntity> findAllByIdIn(Collection<UUID> ids);
}
