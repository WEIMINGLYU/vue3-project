package com.tenantflow.web.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class OpsDtos {
  private OpsDtos() {}

  public record ComponentStatus(String name, String status, String detail) {}

  public record LogRow(String id, String level, String source, String message, Instant createdAt) {}

  public record AlertRow(String id, String severity, String title, String message, boolean acknowledged, Instant createdAt) {}

  public record SystemStatusResponse(
      String status,
      Instant checkedAt,
      Map<String, Object> metrics,
      List<ComponentStatus> components,
      List<LogRow> errorLogs,
      List<AlertRow> alerts) {}
}
