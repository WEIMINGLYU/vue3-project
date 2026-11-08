package com.tenantflow.repository;

import com.tenantflow.domain.AppUser;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppUserRepository extends JpaRepository<AppUser, String> {
  Optional<AppUser> findByKeycloakUserId(String keycloakUserId);
  Optional<AppUser> findByEmailIgnoreCase(String email);
}
