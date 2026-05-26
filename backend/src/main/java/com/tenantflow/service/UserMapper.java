package com.tenantflow.service;

import com.tenantflow.domain.AppUser;
import com.tenantflow.domain.Permission;
import com.tenantflow.domain.Role;
import com.tenantflow.domain.Tenant;
import com.tenantflow.web.dto.TenantDto;
import com.tenantflow.web.dto.UserProfileDto;
import java.util.Comparator;

import static java.util.stream.Collectors.toList;

public final class UserMapper {
  private UserMapper() {}

  public static UserProfileDto toProfile(AppUser user) {
    var roles = user.getRoles().stream()
        .map(Role::getCode)
        .sorted()
        .toList();
    var permissions = user.getRoles().stream()
        .flatMap(role -> role.getPermissions().stream())
        .map(Permission::getCode)
        .distinct()
        .sorted()
        .toList();
    var tenants = user.getTenants().stream()
        .sorted(Comparator.comparing(Tenant::getCode))
        .map(tenant -> new TenantDto(tenant.getCode(), tenant.getName()))
        .collect(toList());

    return new UserProfileDto(user.getId(), user.getName(), user.getEmail(), roles, permissions, tenants);
  }
}
