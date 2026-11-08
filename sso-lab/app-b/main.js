import Keycloak from 'keycloak-js'
import './style.css'
const keycloak = new Keycloak({ url: 'http://127.0.0.1:9090', realm: 'sso-learning', clientId: 'tenantflow-b' })
const state = document.querySelector('#state')
const identity = document.querySelector('#identity')
const orders = document.querySelector('#orders')
const localButton = document.querySelector('#local')
const logoutKey = 'tenantflow-b-local-logout'
// Migrate the earlier tab-only marker; store only a logout preference, never tokens.
if (sessionStorage.getItem(logoutKey) === 'true') {
  localStorage.setItem(logoutKey, 'true')
  sessionStorage.removeItem(logoutKey)
}
let locallyLoggedOut = localStorage.getItem(logoutKey) === 'true'
function showLoggedOut() {
  identity.replaceChildren()
  orders.replaceChildren()
  document.querySelectorAll('section').forEach(section => { section.hidden = true })
  localButton.disabled = true
  state.classList.add('logged-out')
  state.replaceChildren()
  item(state, 'strong', '系统 B 已退出')
  item(state, 'span', '身份和订单已隐藏。统一认证中心会话仍保留，系统 A 不受影响。')
  const button = item(state, 'button', '重新进入 B（验证免密登录）')
  button.onclick = () => {
    localStorage.removeItem(logoutKey)
    keycloak.login({ redirectUri: location.origin + '/' }).catch(error => { state.textContent = error.message || '重新登录失败，请刷新重试。' })
  }
}
function item(parent, tag, value) { const el = document.createElement(tag); el.textContent = value; parent.append(el); return el }
async function api(path) {
  if (locallyLoggedOut || !keycloak.authenticated) throw new Error('系统 B 已退出，请重新进入')
  await keycloak.updateToken(30)
  if (locallyLoggedOut || !keycloak.authenticated) throw new Error('系统 B 已退出，请重新进入')
  const response = await fetch('/api' + path, { headers: { Authorization: `Bearer ${keycloak.token}`, 'X-Tenant-ID': 'tenant-a' } })
  if (!response.ok) throw new Error(`B 后端请求失败：${response.status}`)
  return response.json()
}
document.querySelector('#logout').onclick = () => keycloak.logout({ redirectUri: location.origin + '/' })
localButton.onclick = async () => {
  locallyLoggedOut = true
  localStorage.setItem(logoutKey, 'true')
  showLoggedOut()
  await keycloak.clearToken()
}

// An explicit logout in another B tab must also hide this tab's data.
window.addEventListener('storage', async (event) => {
  if (event.key !== logoutKey || event.newValue !== 'true') return
  locallyLoggedOut = true
  showLoggedOut()
  await keycloak.clearToken()
})

try {
  // login-required makes clearToken() automatically log in again. Use explicit login instead.
  const authenticated = await keycloak.init({ pkceMethod: 'S256', checkLoginIframe: false, redirectUri: location.origin + '/' })
  if (locallyLoggedOut) {
    await keycloak.clearToken()
    showLoggedOut()
  } else if (!authenticated) {
    await keycloak.login({ redirectUri: location.origin + '/' })
  } else {
    const user = await api('/auth/me')
    const tenant = user.tenants?.[0]?.id
    if (!tenant) throw new Error('尚未分配业务租户，请联系管理员。')
    const data = await api(`/reports/orders?tenantId=${encodeURIComponent(tenant)}&page=1&pageSize=5`)
    if (!locallyLoggedOut) {
      state.textContent = '已通过统一认证中心登录。B 后端已独立验证令牌。'
      for (const [label, value] of [['姓名',user.name],['账号',user.email],['身份主体 sub',keycloak.idTokenParsed.sub],['客户端',keycloak.tokenParsed.azp],['令牌受众',[].concat(keycloak.tokenParsed.aud).join(', ')]]) { item(identity,'dt',label); item(identity,'dd',value) }
      for (const row of data.records) item(orders, 'p', `${row.orderNo} · ${row.customerName} · ${row.statusLabel}`)
    }
  }
} catch (error) { if (!locallyLoggedOut) state.textContent = error.message || '登录失败，请检查认证中心和 B 后端。' }
