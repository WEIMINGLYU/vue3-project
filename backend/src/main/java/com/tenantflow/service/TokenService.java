package com.tenantflow.service;

import com.tenantflow.domain.AppUser;
import com.tenantflow.repository.AppUserRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class TokenService {
  private final AppUserRepository users;
  private final Optional<StringRedisTemplate> redis;
  private final long tokenTtlSeconds;
  private final Map<String, SessionValue> memorySessions = new ConcurrentHashMap<>();

  public TokenService(
      AppUserRepository users,
      Optional<StringRedisTemplate> redis,
      @Value("${tenantflow.security.token-ttl-seconds}") long tokenTtlSeconds) {
    this.users = users;
    this.redis = redis;
    this.tokenTtlSeconds = tokenTtlSeconds;
  }

  public SessionToken issue(AppUser user) {
    var token = "tf_" + UUID.randomUUID();
    var expiresAt = Instant.now().plusSeconds(tokenTtlSeconds);
    var key = key(token);
    try {
      redis.ifPresent(template ->
          template.opsForValue().set(key, user.getId(), Duration.ofSeconds(tokenTtlSeconds)));
    } catch (RuntimeException ignored) {
      memorySessions.put(token, new SessionValue(user.getId(), expiresAt));
    }
    if (redis.isEmpty()) {
      memorySessions.put(token, new SessionValue(user.getId(), expiresAt));
    }
    return new SessionToken(token, "rf_" + UUID.randomUUID(), expiresAt);
  }

  public Optional<AppUser> resolve(String token) {
    if (token == null || token.isBlank()) {
      return Optional.empty();
    }
    try {
      if (redis.isPresent()) {
        var userId = redis.get().opsForValue().get(key(token));
        if (userId != null) {
          return users.findById(userId).filter(AppUser::isEnabled);
        }
      }
    } catch (RuntimeException ignored) {
      // Redis should improve resilience, not prevent local development.
    }
    var session = memorySessions.get(token);
    if (session == null || session.expiresAt().isBefore(Instant.now())) {
      memorySessions.remove(token);
      return Optional.empty();
    }
    return users.findById(session.userId()).filter(AppUser::isEnabled);
  }

  private String key(String token) {
    return "tenantflow:session:" + token;
  }

  public record SessionToken(String accessToken, String refreshToken, Instant expiresAt) {}

  private record SessionValue(String userId, Instant expiresAt) {}
}
