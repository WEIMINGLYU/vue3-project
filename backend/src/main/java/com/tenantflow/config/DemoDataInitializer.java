package com.tenantflow.config;

import com.tenantflow.domain.AlertEvent;
import com.tenantflow.domain.AppUser;
import com.tenantflow.domain.OrderReport;
import com.tenantflow.domain.Permission;
import com.tenantflow.domain.Role;
import com.tenantflow.domain.SystemLog;
import com.tenantflow.domain.Tenant;
import com.tenantflow.repository.AlertEventRepository;
import com.tenantflow.repository.AppUserRepository;
import com.tenantflow.repository.OrderReportRepository;
import com.tenantflow.repository.PermissionRepository;
import com.tenantflow.repository.RoleRepository;
import com.tenantflow.repository.SystemLogRepository;
import com.tenantflow.repository.TenantRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DemoDataInitializer implements ApplicationRunner {
  private final TenantRepository tenants;
  private final PermissionRepository permissions;
  private final RoleRepository roles;
  private final AppUserRepository users;
  private final OrderReportRepository orders;
  private final SystemLogRepository logs;
  private final AlertEventRepository alerts;
  private final PasswordEncoder passwordEncoder;

  public DemoDataInitializer(
      TenantRepository tenants,
      PermissionRepository permissions,
      RoleRepository roles,
      AppUserRepository users,
      OrderReportRepository orders,
      SystemLogRepository logs,
      AlertEventRepository alerts,
      PasswordEncoder passwordEncoder) {
    this.tenants = tenants;
    this.permissions = permissions;
    this.roles = roles;
    this.users = users;
    this.orders = orders;
    this.logs = logs;
    this.alerts = alerts;
    this.passwordEncoder = passwordEncoder;
  }

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    if (users.findByEmailIgnoreCase("alex.chen@example.com").isPresent()) {
      ensurePassword("alex.chen@example.com", "admin123");
      ensurePassword("ops.manager@example.com", "admin123");
      return;
    }

    var tenantA = tenant("tenant-a", "华东事业部");
    var tenantB = tenant("tenant-b", "海外渠道中心");

    var dashboard = permission("DASHBOARD_VIEW", "查看业务看板", "允许访问业务一览和运营数据。");
    var userManage = permission("USER_MANAGE", "用户管理", "允许维护用户、角色和租户授权。");
    var roleManage = permission("ROLE_MANAGE", "角色权限管理", "允许维护角色和权限点。");
    var opsView = permission("OPS_VIEW", "系统运维查看", "允许查看系统健康、日志和告警。");
    var alertManage = permission("ALERT_MANAGE", "报警处理", "允许触发和确认报警。");

    var admin = role("ADMIN", "系统管理员", List.of(dashboard, userManage, roleManage, opsView, alertManage));
    var analyst = role("ANALYST", "运营分析师", List.of(dashboard, opsView));

    var alex = user("alex.chen@example.com", "Alex Chen", "admin123", List.of(admin, analyst), List.of(tenantA, tenantB));
    user("ops.manager@example.com", "Ops Manager", "admin123", List.of(admin), List.of(tenantA, tenantB));

    order("SO-202605-001", "宁波卓越贸易", "ACTIVE", "14800.50", tenantA);
    order("SO-202605-002", "上海北辰制造", "PENDING", "38600.00", tenantA);
    order("SO-202605-003", "杭州未来科技", "BLOCKED", "9200.35", tenantA);
    order("SO-202605-004", "苏州星河供应链", "ACTIVE", "72150.00", tenantA);
    order("GL-202605-001", "Tokyo Retail Group", "ACTIVE", "51800.80", tenantB);
    order("GL-202605-002", "Singapore Channel Hub", "PENDING", "28420.45", tenantB);
    order("GL-202605-003", "Seoul Medical Partners", "BLOCKED", "19440.00", tenantB);

    log("INFO", "BOOT", "系统初始化完成，MySQL 表结构和基础数据已准备。");
    log("ERROR", "PAYMENT", "示例错误：第三方支付网关响应超时。");
    alert("MEDIUM", "示例报警", "最近一小时内检测到示例错误日志，请在真实环境接入企业微信/钉钉/Webhook。");

    users.save(alex);
  }

  private Tenant tenant(String code, String name) {
    var tenant = new Tenant();
    tenant.setCode(code);
    tenant.setName(name);
    return tenants.save(tenant);
  }

  private void ensurePassword(String email, String password) {
    users.findByEmailIgnoreCase(email).ifPresent(user -> {
      if (user.getPasswordHash() == null || user.getPasswordHash().isBlank()) {
        user.setPasswordHash(passwordEncoder.encode(password));
        users.save(user);
      }
    });
  }

  private Permission permission(String code, String name, String description) {
    var permission = new Permission();
    permission.setCode(code);
    permission.setName(name);
    permission.setDescription(description);
    return permissions.save(permission);
  }

  private Role role(String code, String name, List<Permission> rolePermissions) {
    var role = new Role();
    role.setCode(code);
    role.setName(name);
    role.getPermissions().addAll(rolePermissions);
    return roles.save(role);
  }

  private AppUser user(String email, String name, String password, List<Role> userRoles, List<Tenant> userTenants) {
    var user = new AppUser();
    user.setEmail(email);
    user.setName(name);
    user.setPasswordHash(passwordEncoder.encode(password));
    user.getRoles().addAll(userRoles);
    user.getTenants().addAll(userTenants);
    return users.save(user);
  }

  private void order(String orderNo, String customerName, String status, String amount, Tenant tenant) {
    var order = new OrderReport();
    order.setOrderNo(orderNo);
    order.setCustomerName(customerName);
    order.setStatus(status);
    order.setAmount(new BigDecimal(amount));
    order.setTenant(tenant);
    orders.save(order);
  }

  private void log(String level, String source, String message) {
    var log = new SystemLog();
    log.setLevel(level);
    log.setSource(source);
    log.setMessage(message);
    logs.save(log);
  }

  private void alert(String severity, String title, String message) {
    var alert = new AlertEvent();
    alert.setSeverity(severity);
    alert.setTitle(title);
    alert.setMessage(message);
    alerts.save(alert);
  }
}
