package com.tenantflow.web.dto;

import java.util.List;

public final class AdminDtos {
  private AdminDtos() {}

  public record UserRow(String id, String name, String email, boolean enabled, List<String> roles, List<TenantDto> tenants) {}

  public record RoleRow(String id, String code, String name, List<String> permissions) {}

  public record PermissionRow(String id, String code, String name, String description) {}
}
