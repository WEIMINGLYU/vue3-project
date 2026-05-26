package com.tenantflow.web;

import com.tenantflow.repository.AppUserRepository;
import com.tenantflow.service.AuditService;
import com.tenantflow.service.TokenService;
import com.tenantflow.service.UserMapper;
import com.tenantflow.web.dto.AuthTokenResponse;
import com.tenantflow.web.dto.LoginRequest;
import com.tenantflow.web.dto.SsoExchangeRequest;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.view.RedirectView;
import com.tenantflow.security.ApiPrincipal;

@RestController
@RequestMapping("/auth")
public class AuthController {
  private final AppUserRepository users;
  private final TokenService tokens;
  private final AuditService audit;
  private final PasswordEncoder passwordEncoder;

  public AuthController(AppUserRepository users, TokenService tokens, AuditService audit, PasswordEncoder passwordEncoder) {
    this.users = users;
    this.tokens = tokens;
    this.audit = audit;
    this.passwordEncoder = passwordEncoder;
  }

  @GetMapping("/sso/login")
  public RedirectView login(@RequestParam("redirect_uri") String redirectUri, @RequestParam(required = false) String tenant) {
    var uri = URI.create(redirectUri + "?code=demo-sso-code" + (tenant == null ? "" : "&tenant=" + tenant));
    return new RedirectView(uri.toString());
  }

  @PostMapping("/sso/exchange")
  public AuthTokenResponse exchange(@Valid @RequestBody SsoExchangeRequest request) {
    var user = users.findByEmailIgnoreCase("alex.chen@example.com")
        .orElseThrow(() -> new IllegalStateException("Seed user not found"));
    var token = tokens.issue(user);
    var profile = UserMapper.toProfile(user);
    var tenantId = request.tenantId() == null || request.tenantId().isBlank()
        ? profile.tenants().get(0).id()
        : request.tenantId();
    audit.info("AUTH", "SSO code exchanged for " + user.getEmail());
    return new AuthTokenResponse(
        token.accessToken(),
        token.refreshToken(),
        token.expiresAt().toEpochMilli(),
        tenantId,
        profile);
  }

  @PostMapping("/login")
  public AuthTokenResponse passwordLogin(@Valid @RequestBody LoginRequest request) {
    var user = users.findByEmailIgnoreCase(request.username())
        .filter(candidate -> candidate.isEnabled()
            && passwordEncoder.matches(request.password(), candidate.getPasswordHash()))
        .orElseThrow(() -> new IllegalArgumentException("用户名或密码错误"));
    var token = tokens.issue(user);
    var profile = UserMapper.toProfile(user);
    var tenantId = request.tenantId() == null || request.tenantId().isBlank()
        ? profile.tenants().get(0).id()
        : request.tenantId();
    audit.info("AUTH", "Password login succeeded for " + user.getEmail());
    return new AuthTokenResponse(
        token.accessToken(),
        token.refreshToken(),
        token.expiresAt().toEpochMilli(),
        tenantId,
        profile);
  }

  @GetMapping("/me")
  public ResponseEntity<?> me(@AuthenticationPrincipal ApiPrincipal principal) {
    return ResponseEntity.ok(UserMapper.toProfile(principal.user()));
  }
}
