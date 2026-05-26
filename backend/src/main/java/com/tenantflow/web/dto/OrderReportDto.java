package com.tenantflow.web.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record OrderReportDto(
    String id,
    String orderNo,
    String customerName,
    String status,
    String statusLabel,
    BigDecimal amount,
    Instant updatedAt,
    String tenantId,
    String tenantName) {}
