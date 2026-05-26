package com.tenantflow.repository;

import com.tenantflow.domain.AlertEvent;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AlertEventRepository extends JpaRepository<AlertEvent, String> {
  List<AlertEvent> findTop20ByOrderByCreatedAtDesc();
}
