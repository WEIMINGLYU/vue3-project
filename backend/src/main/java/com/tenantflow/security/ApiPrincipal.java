package com.tenantflow.security;

import com.tenantflow.domain.AppUser;
import java.security.Principal;

public class ApiPrincipal implements Principal {
  private final AppUser user;

  public ApiPrincipal(AppUser user) {
    this.user = user;
  }

  @Override
  public String getName() {
    return user.getEmail();
  }

  public AppUser user() {
    return user;
  }
}
