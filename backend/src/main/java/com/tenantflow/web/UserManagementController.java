package com.tenantflow.web;
import com.tenantflow.repository.TenantRepository;
import com.tenantflow.service.ManagedUserService;
import com.tenantflow.web.dto.CreateManagedUserRequest;
import com.tenantflow.web.dto.AdminDtos.UserRow;
import com.tenantflow.web.dto.TenantDto;
import jakarta.validation.Valid;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
@ConditionalOnProperty(name="tenantflow.users.enabled",havingValue="true")
public class UserManagementController {
 private final ManagedUserService service;private final TenantRepository tenants;
 public UserManagementController(ManagedUserService service,TenantRepository tenants) {this.service=service;this.tenants=tenants;}
 @GetMapping("/user-management/status") public Object status() {return java.util.Map.of("configured",service.configured());}
 @GetMapping("/tenants") public Object tenants() {return tenants.findAll().stream().map(t->new TenantDto(t.getCode(),t.getName())).toList();}
 @PostMapping("/users") @ResponseStatus(HttpStatus.CREATED)
 public UserRow create(@Valid @RequestBody CreateManagedUserRequest request) {
  var u=service.create(request);return new UserRow(u.getId(),u.getName(),u.getEmail(),u.isEnabled(),
   u.getRoles().stream().map(r->r.getCode()).sorted().toList(),u.getTenants().stream().map(t->new TenantDto(t.getCode(),t.getName())).toList());
 }
}
