package com.tenantflow.web;

import com.tenantflow.domain.OrderReport;
import com.tenantflow.repository.OrderReportRepository;
import com.tenantflow.web.dto.OrderReportDto;
import com.tenantflow.web.dto.PageResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/reports")
public class ReportController {
  private final OrderReportRepository reports;

  public ReportController(OrderReportRepository reports) {
    this.reports = reports;
  }

  @GetMapping("/orders")
  public PageResponse<OrderReportDto> orders(
      @RequestHeader(value = "X-Tenant-ID", required = false) String tenantHeader,
      @RequestParam(required = false) String tenantId,
      @RequestParam(defaultValue = "") String keyword,
      @RequestParam(defaultValue = "ALL") String status,
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "10") int pageSize) {
    var resolvedTenant = tenantId != null && !tenantId.isBlank() ? tenantId : tenantHeader;
    if (resolvedTenant == null || resolvedTenant.isBlank()) {
      resolvedTenant = "tenant-a";
    }
    var result = reports.search(resolvedTenant, keyword == null ? "" : keyword, status, PageRequest.of(Math.max(0, page - 1), pageSize));
    return new PageResponse<>(
        result.map(this::toDto).toList(),
        result.getTotalElements(),
        page,
        pageSize);
  }

  private OrderReportDto toDto(OrderReport report) {
    return new OrderReportDto(
        report.getId(),
        report.getOrderNo(),
        report.getCustomerName(),
        report.getStatus(),
        switch (report.getStatus()) {
          case "ACTIVE" -> "已完成";
          case "PENDING" -> "处理中";
          case "BLOCKED" -> "已阻塞";
          default -> report.getStatus();
        },
        report.getAmount(),
        report.getUpdatedAt(),
        report.getTenant().getCode(),
        report.getTenant().getName());
  }
}
