package com.tenantflow.service;

import com.tenantflow.domain.AlertEvent;
import com.tenantflow.domain.SystemLog;
import com.tenantflow.repository.AlertEventRepository;
import com.tenantflow.repository.SystemLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {
  private final SystemLogRepository logs;
  private final AlertEventRepository alerts;

  public AuditService(SystemLogRepository logs, AlertEventRepository alerts) {
    this.logs = logs;
    this.alerts = alerts;
  }

  @Transactional
  public void info(String source, String message) {
    write("INFO", source, message);
  }

  @Transactional
  public void error(String source, String message) {
    write("ERROR", source, message);
    var alert = new AlertEvent();
    alert.setSeverity("HIGH");
    alert.setTitle("系统错误");
    alert.setMessage(message);
    alerts.save(alert);
  }

  private void write(String level, String source, String message) {
    var log = new SystemLog();
    log.setLevel(level);
    log.setSource(source);
    log.setMessage(message);
    logs.save(log);
  }
}
