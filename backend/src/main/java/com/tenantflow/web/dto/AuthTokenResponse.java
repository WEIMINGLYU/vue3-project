package com.tenantflow.web.dto;

public record AuthTokenResponse(
    String accessToken,
    String refreshToken,
    long expiresAt,
    String tenantId,
    UserProfileDto user) {}
