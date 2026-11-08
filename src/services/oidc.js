import Keycloak from 'keycloak-js'

export const oidcEnabled = import.meta.env.VITE_SSO_ENABLED === 'true'
export const oidc = oidcEnabled ? new Keycloak({
  url: import.meta.env.VITE_SSO_URL,
  realm: import.meta.env.VITE_SSO_REALM,
  clientId: import.meta.env.VITE_SSO_CLIENT,
}) : null

export async function initOidc() {
  if (!oidc) return false
  return oidc.init({ onLoad: 'login-required', pkceMethod: 'S256', checkLoginIframe: false,
    redirectUri: window.location.origin + (['/', '/login', '/sso/callback'].includes(window.location.pathname) ? '/overview' : window.location.pathname) })
}
export async function getOidcToken() {
  if (!oidc?.authenticated) throw new Error('SSO 会话尚未建立')
  try { await oidc.updateToken(30) } catch (error) {
    await oidc.login()
    throw error
  }
  return oidc.token
}
export function logoutOidc() {
  return oidc.logout({ redirectUri: window.location.origin + '/' })
}
