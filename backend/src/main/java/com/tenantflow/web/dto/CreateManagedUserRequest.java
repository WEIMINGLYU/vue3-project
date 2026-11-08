package com.tenantflow.web.dto;
import jakarta.validation.constraints.*;
import java.util.List;
public record CreateManagedUserRequest(
 @NotBlank @Size(max=100) String name,
 @NotBlank @Email @Size(max=254) String email,
 @NotBlank @Size(min=12,max=128) String initialPassword,
 @NotEmpty List<@NotBlank String> roleCodes,
 @NotEmpty List<@NotBlank String> tenantCodes,
 boolean allowSystemB) {
 @Override public String toString() { return "CreateManagedUserRequest[redacted]"; }
}
