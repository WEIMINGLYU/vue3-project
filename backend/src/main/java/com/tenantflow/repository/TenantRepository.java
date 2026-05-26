package com.tenantflow.repository;

import com.tenantflow.domain.Tenant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TenantRepository extends JpaRepository<Tenant, String> {
  Optional<Tenant> findByCode(String code);
}
