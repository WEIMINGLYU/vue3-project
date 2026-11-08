package com.tenantflow;

import com.tenantflow.repository.AppUserRepository;
import com.tenantflow.service.KeycloakUserAdmin;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;
import com.fasterxml.jackson.databind.ObjectMapper;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest(properties={
 "spring.datasource.url=jdbc:h2:mem:users-test;MODE=MySQL;DB_CLOSE_DELAY=-1",
 "spring.datasource.driver-class-name=org.h2.Driver",
 "spring.datasource.username=sa", "spring.datasource.password=",
 "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
 "tenantflow.sso.enabled=true", "tenantflow.sso.issuer=http://127.0.0.1:9090/realms/sso-learning",
 "tenantflow.sso.client=tenantflow-a", "tenantflow.sso.audience=api-a", "tenantflow.users.enabled=true",
 "spring.data.redis.repositories.enabled=false", "spring.jpa.hibernate.ddl-auto=create-drop"})
@AutoConfigureMockMvc
class UserManagementTest {
 @Autowired MockMvc mvc; @Autowired ObjectMapper json; @Autowired AppUserRepository users;
 @MockBean KeycloakUserAdmin keycloak;
 Map<String,Object> body(String email) {return new HashMap<>(Map.of("name","学习用户","email",email,
  "initialPassword","Test-Only-Password!","roleCodes",List.of("ANALYST"),"tenantCodes",List.of("tenant-a"),"allowSystemB",true));}
 @Test void adminCanCreateSsoLinkedUserWithoutSavingPassword() throws Exception {
  String id=UUID.randomUUID().toString();when(keycloak.create(anyString(),anyString(),anyString(),anyList())).thenReturn(id);
  mvc.perform(post("/admin/users").with(user("admin").roles("ADMIN")).contentType("application/json").content(json.writeValueAsString(body("new-user@example.com"))))
   .andExpect(status().isCreated()).andExpect(jsonPath("$.email").value("new-user@example.com"))
   .andExpect(jsonPath("$.roles[0]").value("ANALYST")).andExpect(jsonPath("$.password").doesNotExist());
  var created=users.findByEmailIgnoreCase("new-user@example.com").orElseThrow();
  assertThat(created.getKeycloakUserId()).isEqualTo(id);assertThat(created.getPasswordHash()).isNull();verify(keycloak).enable(id);
 }
 @Test void nonAdminCannotCreateOrListUsers() throws Exception {
  mvc.perform(post("/admin/users").with(user("analyst").roles("ANALYST")).contentType("application/json").content(json.writeValueAsString(body("denied@example.com")))).andExpect(status().isForbidden());
  mvc.perform(get("/admin/users").with(user("analyst").roles("ANALYST"))).andExpect(status().isForbidden());verifyNoInteractions(keycloak);
 }
 @Test void invalidPasswordIsRejectedBeforeCallingIdentityProvider() throws Exception {
  var input=body("invalid@example.com");input.put("initialPassword","short");
  mvc.perform(post("/admin/users").with(user("admin").roles("ADMIN")).contentType("application/json").content(json.writeValueAsString(input)))
   .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").exists());verifyNoInteractions(keycloak);
 }
 @Test void unknownTenantIsRejectedBeforeCreatingAccount() throws Exception {
  var input=body("tenant@example.com");input.put("tenantCodes",List.of("missing"));
  mvc.perform(post("/admin/users").with(user("admin").roles("ADMIN")).contentType("application/json").content(json.writeValueAsString(input))).andExpect(status().isBadRequest());verifyNoInteractions(keycloak);
 }
 @Test void duplicateLocalEmailIsConflict() throws Exception {
  mvc.perform(post("/admin/users").with(user("admin").roles("ADMIN")).contentType("application/json").content(json.writeValueAsString(body("alex.chen@example.com")))).andExpect(status().isConflict());verifyNoInteractions(keycloak);
 }
 @Test void identityProviderFailureRollsBackLocalUserAndCompensates() throws Exception {
  String id=UUID.randomUUID().toString();when(keycloak.create(anyString(),anyString(),anyString(),anyList())).thenReturn(id);
  doThrow(new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_GATEWAY,"认证中心不可用")).when(keycloak).enable(id);
  mvc.perform(post("/admin/users").with(user("admin").roles("ADMIN")).contentType("application/json").content(json.writeValueAsString(body("rollback@example.com")))).andExpect(status().isBadGateway());
  assertThat(users.findByEmailIgnoreCase("rollback@example.com")).isEmpty();verify(keycloak).remove(id);
 }
}
