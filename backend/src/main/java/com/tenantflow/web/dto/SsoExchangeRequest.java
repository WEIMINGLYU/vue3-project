package com.tenantflow.web.dto;

import jakarta.validation.constraints.NotBlank;

public record SsoExchangeRequest(@NotBlank String code, String tenantId, String redirectUri) {}
