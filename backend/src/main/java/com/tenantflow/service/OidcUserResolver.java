package com.tenantflow.service;
import com.tenantflow.domain.AppUser;
import com.tenantflow.repository.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class OidcUserResolver {
 private final AppUserRepository users;private final RoleRepository roles;private final TenantRepository tenants;private final boolean allowProvisioning;
 private final org.springframework.transaction.support.TransactionTemplate transaction;
 public OidcUserResolver(AppUserRepository users,RoleRepository roles,TenantRepository tenants,@Value("${tenantflow.sso.provision-b:false}") boolean allowProvisioning, org.springframework.transaction.PlatformTransactionManager manager) {
  this.users=users;this.roles=roles;this.tenants=tenants;this.allowProvisioning=allowProvisioning;transaction=new org.springframework.transaction.support.TransactionTemplate(manager);
 }
 public synchronized AppUser resolve(Jwt token) {
  return transaction.execute(status -> resolveInTransaction(token));
 }
 private AppUser resolveInTransaction(Jwt token) {
  String subject=token.getSubject();
  if(!Boolean.TRUE.equals(token.getClaimAsBoolean("email_verified"))) throw denied();
  // Compatibility for the original lab realm before its standard 'basic' scope is installed.
  if(subject==null || subject.isBlank()) {
   String legacyEmail=token.getClaimAsString("email");
   if(!Set.of("alex.chen@example.com","ops.manager@example.com").contains(legacyEmail)) throw denied();
   return enabled(users.findByEmailIgnoreCase(legacyEmail).orElseThrow(this::denied));
  }
  var bound=users.findByKeycloakUserId(subject);if(bound.isPresent()) return enabled(bound.get());
  String email=token.getClaimAsString("email");if(email==null||email.isBlank()) throw denied();
  var existing=users.findByEmailIgnoreCase(email);
  if(existing.isPresent()) {
   var u=enabled(existing.get());if(u.getKeycloakUserId()!=null) throw denied();
   u.setKeycloakUserId(subject);return users.saveAndFlush(u);
  }
  var codes=token.getClaimAsStringList("tenantflow_b_tenants");
  if(!allowProvisioning||codes==null||codes.isEmpty()) throw denied();
  var selected=tenants.findAll().stream().filter(t->codes.contains(t.getCode())).toList();
  if(selected.isEmpty()||selected.size()!=new HashSet<>(codes).size()) throw denied();
  var analyst=roles.findAll().stream().filter(r->r.getCode().equals("ANALYST")).findFirst().orElseThrow(this::denied);
  var u=new AppUser();u.setEmail(email.toLowerCase(Locale.ROOT));u.setKeycloakUserId(subject);
  String name=token.getClaimAsString("name");u.setName(name==null||name.isBlank()?email:name);
  u.getRoles().add(analyst);u.getTenants().addAll(selected);return users.saveAndFlush(u);
 }
 private AppUser enabled(AppUser u) {if(!u.isEnabled()) throw denied();return u;}
 private BadCredentialsException denied() {return new BadCredentialsException("Account not provisioned or disabled");}
}
