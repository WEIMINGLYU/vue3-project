package com.tenantflow;
import com.tenantflow.domain.*;
import com.tenantflow.repository.*;
import com.tenantflow.service.OidcUserResolver;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;
class OidcUserResolverTest {
 final AppUserRepository users=mock(AppUserRepository.class);
 final RoleRepository roles=mock(RoleRepository.class);
 final TenantRepository tenants=mock(TenantRepository.class);
 final PlatformTransactionManager transactions=mock(PlatformTransactionManager.class);
 Jwt token(boolean verified,List<String> codes) {
  var b=Jwt.withTokenValue("test-only").header("alg","RS256").subject("new-subject")
   .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(300))
   .claim("email","new@example.com").claim("email_verified",verified).claim("name","New User");
  if(codes!=null) b.claim("tenantflow_b_tenants",codes);return b.build();
 }
 OidcUserResolver resolver(boolean allow) {
  when(transactions.getTransaction(any())).thenReturn(mock(TransactionStatus.class));
  return new OidcUserResolver(users,roles,tenants,allow,transactions);
 }
 @Test void missingBGrantDoesNotCreateUser() {
  assertThatThrownBy(()->resolver(true).resolve(token(true,null))).isInstanceOf(BadCredentialsException.class);
  verify(users,never()).saveAndFlush(any());
 }
 @Test void aNeverAutoProvisionsUnknownUser() {
  assertThatThrownBy(()->resolver(false).resolve(token(true,List.of("tenant-a")))).isInstanceOf(BadCredentialsException.class);
  verify(users,never()).saveAndFlush(any());
 }
 @Test void unverifiedEmailIsRejected() {
  assertThatThrownBy(()->resolver(true).resolve(token(false,List.of("tenant-a")))).isInstanceOf(BadCredentialsException.class);
  verifyNoInteractions(users);
 }
 @Test void bCreatesOnlyAnalystWithExplicitlyGrantedTenants() {
  var tenant=new Tenant();tenant.setCode("tenant-a");tenant.setName("A");
  var analyst=new Role();analyst.setCode("ANALYST");var admin=new Role();admin.setCode("ADMIN");
  when(tenants.findAll()).thenReturn(List.of(tenant));when(roles.findAll()).thenReturn(List.of(analyst,admin));
  when(users.saveAndFlush(any())).thenAnswer(i->i.getArgument(0));
  var u=resolver(true).resolve(token(true,List.of("tenant-a")));
  assertThat(u.getKeycloakUserId()).isEqualTo("new-subject");assertThat(u.getRoles()).containsExactly(analyst);
  assertThat(u.getTenants()).containsExactly(tenant);assertThat(u.getPasswordHash()).isNull();
 }
 @Test void localDisabledUserRemainsRejected() {
  var u=new AppUser();u.setEnabled(false);when(users.findByKeycloakUserId("new-subject")).thenReturn(Optional.of(u));
  assertThatThrownBy(()->resolver(true).resolve(token(true,List.of("tenant-a")))).isInstanceOf(BadCredentialsException.class);
 }
}
