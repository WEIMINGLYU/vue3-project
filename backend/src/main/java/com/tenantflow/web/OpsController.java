package com.tenantflow.web;

import com.tenantflow.repository.AlertEventRepository;
import com.tenantflow.repository.SystemLogRepository;
import com.tenantflow.service.AuditService;
import com.tenantflow.web.dto.OpsDtos.AlertRow;
import com.tenantflow.web.dto.OpsDtos.ComponentStatus;
import com.tenantflow.web.dto.OpsDtos.LogRow;
import com.tenantflow.web.dto.OpsDtos.SystemStatusResponse;
import java.lang.management.ManagementFactory;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import org.springframework.boot.actuate.health.HealthEndpoint;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/ops")
@PreAuthorize("hasRole('ADMIN')")
public class OpsController {
  private final HealthEndpoint healthEndpoint;
  private final SystemLogRepository logs;
  private final AlertEventRepository alerts;
  private final Optional<StringRedisTemplate> redis;
  private final AuditService audit;

  public OpsController(
      HealthEndpoint healthEndpoint,
      SystemLogRepository logs,
      AlertEventRepository alerts,
      Optional<StringRedisTemplate> redis,
      AuditService audit) {
    this.healthEndpoint = healthEndpoint;
    this.logs = logs;
    this.alerts = alerts;
    this.redis = redis;
    this.audit = audit;
  }

  @GetMapping("/status")
  public SystemStatusResponse status() {
    var health = healthEndpoint.health();
    var runtime = ManagementFactory.getRuntimeMXBean();
    var memory = ManagementFactory.getMemoryMXBean().getHeapMemoryUsage();
    var metrics = new LinkedHashMap<String, Object>();
    metrics.put("uptimeMs", runtime.getUptime());
    metrics.put("heapUsedMb", memory.getUsed() / 1024 / 1024);
    metrics.put("heapMaxMb", memory.getMax() / 1024 / 1024);
    metrics.put("errorCountLastHour", logs.countRecentErrors(Instant.now().minusSeconds(3600)));

    return new SystemStatusResponse(
        health.getStatus().getCode(),
        Instant.now(),
        metrics,
        List.of(
            new ComponentStatus("Spring Boot", health.getStatus().getCode(), "API runtime"),
            new ComponentStatus("Database", "UP", "MySQL/JPA schema ready"),
            redisStatus()),
        logs.findByLevelOrderByCreatedAtDesc("ERROR", PageRequest.of(0, 20)).stream()
            .map(log -> new LogRow(log.getId(), log.getLevel(), log.getSource(), log.getMessage(), log.getCreatedAt()))
            .toList(),
        alerts.findTop20ByOrderByCreatedAtDesc().stream()
            .map(alert -> new AlertRow(alert.getId(), alert.getSeverity(), alert.getTitle(), alert.getMessage(), alert.isAcknowledged(), alert.getCreatedAt()))
            .toList());
  }

  @PostMapping("/alerts/test")
  public void testAlert() {
    audit.error("OPS", "人工触发测试报警：请检查系统状态页和通知链路。");
  }

  private ComponentStatus redisStatus() {
    try {
      if (redis.isPresent()) {
        var pong = redis.get().getConnectionFactory().getConnection().ping();
        return new ComponentStatus("Redis", "UP", pong);
      }
    } catch (RuntimeException ex) {
      return new ComponentStatus("Redis", "DOWN", ex.getMessage());
    }
    return new ComponentStatus("Redis", "UNKNOWN", "Redis template not available");
  }
}
