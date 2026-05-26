const trimSlash = (value) => value?.replace(/\/+$/, '') || ''

export const appConfig = {
  appName: import.meta.env.VITE_APP_NAME || 'TenantFlow Console',
  apiBaseUrl: trimSlash(import.meta.env.VITE_API_BASE_URL || '/api'),
  ssoLoginPath: import.meta.env.VITE_SSO_LOGIN_PATH || '/auth/sso/login',
  ssoExchangePath: import.meta.env.VITE_SSO_EXCHANGE_PATH || '/auth/sso/exchange',
  passwordLoginPath: import.meta.env.VITE_PASSWORD_LOGIN_PATH || '/auth/login',
  userProfilePath: import.meta.env.VITE_USER_PROFILE_PATH || '/auth/me',
  overviewPath: import.meta.env.VITE_OVERVIEW_PATH || '/reports/orders',
  systemStatusPath: import.meta.env.VITE_SYSTEM_STATUS_PATH || '/ops/status',
  testAlertPath: import.meta.env.VITE_TEST_ALERT_PATH || '/ops/alerts/test',
  tenantHeader: import.meta.env.VITE_TENANT_HEADER || 'X-Tenant-ID',
  useMockApi: import.meta.env.VITE_USE_MOCK_API === 'true',
}
