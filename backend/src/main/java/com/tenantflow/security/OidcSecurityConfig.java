package com.tenantflow.security;

import com.tenantflow.repository.AppUserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity
@ConditionalOnProperty(name = "tenantflow.sso.enabled", havingValue = "true")
public class OidcSecurityConfig {
  @Bean
  JwtDecoder oidcDecoder(@Value("${tenantflow.sso.issuer}") String issuer,
      @Value("${tenantflow.sso.client}") String client,
      @Value("${tenantflow.sso.audience}") String audience) {
    var decoder = NimbusJwtDecoder.withJwkSetUri(issuer + "/protocol/openid-connect/certs").build();
    OAuth2TokenValidator<Jwt> target = jwt ->
        jwt.getAudience().contains(audience) && client.equals(jwt.getClaimAsString("azp"))
        ? OAuth2TokenValidatorResult.success()
        : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Wrong audience or client", null));
    decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer(issuer), target));
    return decoder;
  }

  @Bean
  SecurityFilterChain oidcChain(HttpSecurity http, com.tenantflow.service.OidcUserResolver users) throws Exception {
    return http.csrf(csrf -> csrf.disable())
        .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(auth -> auth
            .requestMatchers("/actuator/health").permitAll()
            .requestMatchers("/auth/login", "/auth/sso/**").denyAll()
            .anyRequest().authenticated())
        .oauth2ResourceServer(resource -> resource.jwt(jwt -> jwt.jwtAuthenticationConverter(token -> {
          var user = users.resolve(token);
          var authorities = user.getRoles().stream()
              .map(role -> new SimpleGrantedAuthority("ROLE_" + role.getCode())).toList();
          return new UsernamePasswordAuthenticationToken(new ApiPrincipal(user), "", authorities);
        })))
        .build();
  }

  @Bean
  PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }
}
