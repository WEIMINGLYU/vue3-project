package com.tenantflow.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "system_logs")
public class SystemLog extends BaseEntity {
  @Column(nullable = false)
  private String level;

  @Column(nullable = false)
  private String source;

  @Column(nullable = false, length = 2000)
  private String message;

  public String getLevel() {
    return level;
  }

  public void setLevel(String level) {
    this.level = level;
  }

  public String getSource() {
    return source;
  }

  public void setSource(String source) {
    this.source = source;
  }

  public String getMessage() {
    return message;
  }

  public void setMessage(String message) {
    this.message = message;
  }
}
