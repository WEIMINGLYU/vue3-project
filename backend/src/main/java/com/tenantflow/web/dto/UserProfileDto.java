package com.tenantflow.web.dto;

import java.util.List;

public record UserProfileDto(
    String id,
    String name,
    String email,
    List<String> roles,
    List<String> permissions,
    List<TenantDto> tenants) {}
