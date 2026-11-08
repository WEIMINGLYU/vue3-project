package com.tenantflow.service;
import com.tenantflow.domain.*;
import com.tenantflow.repository.*;
import com.tenantflow.web.dto.CreateManagedUserRequest;
import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.web.server.ResponseStatusException;
@Service
@ConditionalOnProperty(name="tenantflow.users.enabled",havingValue="true")
public class ManagedUserService {
 private final AppUserRepository users;private final RoleRepository roles;private final TenantRepository tenants;
 private final KeycloakUserAdmin keycloak;private final AuditService audit;private final TransactionTemplate transaction;
 public ManagedUserService(AppUserRepository users,RoleRepository roles,TenantRepository tenants,KeycloakUserAdmin keycloak,AuditService audit,PlatformTransactionManager manager) {
  this.users=users;this.roles=roles;this.tenants=tenants;this.keycloak=keycloak;this.audit=audit;transaction=new TransactionTemplate(manager);
 }
 public boolean configured() {return keycloak.configured();}
 public AppUser create(CreateManagedUserRequest input) {
  String email=input.email().strip().toLowerCase(Locale.ROOT),name=input.name().strip();
  if(name.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"姓名不能为空。");
  if(users.findByEmailIgnoreCase(email).isPresent()) throw new ResponseStatusException(HttpStatus.CONFLICT,"该邮箱在系统 A 中已存在。");
  var roleCodes=new HashSet<>(input.roleCodes());var tenantCodes=new HashSet<>(input.tenantCodes());
  var selectedRoles=roles.findAll().stream().filter(r->roleCodes.contains(r.getCode())).toList();
  var selectedTenants=tenants.findAll().stream().filter(t->tenantCodes.contains(t.getCode())).toList();
  if(selectedRoles.size()!=roleCodes.size()||selectedTenants.size()!=tenantCodes.size()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"角色或租户不存在。");
  String id=keycloak.create(email,name,input.initialPassword(),input.allowSystemB()?new ArrayList<>(tenantCodes):List.of());
  try {
   return transaction.execute(status->{
    var u=new AppUser();u.setEmail(email);u.setName(name);u.setKeycloakUserId(id);
    u.getRoles().addAll(selectedRoles);u.getTenants().addAll(selectedTenants);users.saveAndFlush(u);
    keycloak.enable(id);audit.info("USER_ADMIN","Created SSO user "+email);return u;
   });
  } catch(RuntimeException failure) {
   try {keycloak.remove(id);} catch(RuntimeException cleanup) {org.slf4j.LoggerFactory.getLogger(getClass()).error("SSO user creation rollback needs administrator review; user id {}",id);}
   throw failure;
  }
 }
}
