package com.tenantflow.web;

import com.tenantflow.domain.Permission;
import com.tenantflow.domain.Role;
import com.tenantflow.domain.Tenant;
import com.tenantflow.repository.AppUserRepository;
import com.tenantflow.repository.PermissionRepository;
import com.tenantflow.repository.RoleRepository;
import com.tenantflow.web.dto.AdminDtos.PermissionRow;
import com.tenantflow.web.dto.AdminDtos.RoleRow;
import com.tenantflow.web.dto.AdminDtos.UserRow;
import com.tenantflow.web.dto.TenantDto;
import java.util.Comparator;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {
  private final AppUserRepository users;
  private final RoleRepository roles;
  private final PermissionRepository permissions;

  public AdminController(AppUserRepository users, RoleRepository roles, PermissionRepository permissions) {
    this.users = users;
    this.roles = roles;
    this.permissions = permissions;
  }

  @GetMapping("/users")
  public Object users() {
    return users.findAll().stream()
        .map(user -> new UserRow(
            user.getId(),
            user.getName(),
            user.getEmail(),
            user.isEnabled(),
            user.getRoles().stream().map(Role::getCode).sorted().toList(),
            user.getTenants().stream()
                .sorted(Comparator.comparing(Tenant::getCode))
                .map(tenant -> new TenantDto(tenant.getCode(), tenant.getName()))
                .toList()))
        .toList();
  }

  @GetMapping("/roles")
  public Object roles() {
    return roles.findAll().stream()
        .map(role -> new RoleRow(
            role.getId(),
            role.getCode(),
            role.getName(),
            role.getPermissions().stream().map(Permission::getCode).sorted().toList()))
        .toList();
  }

  @GetMapping("/permissions")
  public Object permissions() {
    return permissions.findAll().stream()
        .map(permission -> new PermissionRow(
            permission.getId(),
            permission.getCode(),
            permission.getName(),
            permission.getDescription()))
        .toList();
  }
}
