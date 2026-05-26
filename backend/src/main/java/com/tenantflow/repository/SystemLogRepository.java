package com.tenantflow.repository;

import com.tenantflow.domain.SystemLog;
import java.time.Instant;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface SystemLogRepository extends JpaRepository<SystemLog, String> {
  List<SystemLog> findByLevelOrderByCreatedAtDesc(String level, Pageable pageable);

  @Query("select count(l) from SystemLog l where l.level = 'ERROR' and l.createdAt >= :since")
  long countRecentErrors(Instant since);
}
