import './assets/main.css'

import { createPinia } from 'pinia'
import { createApp } from 'vue'

import App from './App.vue'
import { initOidc, oidc, oidcEnabled } from './services/oidc'
import { useAuthStore } from './stores/auth'
import { useTenantStore } from './stores/tenant'

const app = createApp(App)
const pinia = createPinia()

app.use(pinia)

const authStore = useAuthStore(pinia)
const tenantStore = useTenantStore(pinia)

authStore.bootstrap()
tenantStore.bootstrap(authStore.user)

async function start() {
  if (oidcEnabled) {
    // Do not trust a mock session restored from localStorage in real SSO mode.
    authStore.clearSession()
    tenantStore.clear()
    await initOidc()
    authStore.setSession({ accessToken: oidc.token, expiresAt: oidc.tokenParsed.exp * 1000 })
    const profile = await authStore.refreshProfile()
    tenantStore.syncFromUser(profile)
  }
  const { default: router } = await import('./router')
  app.use(router)
  app.mount('#app')
}
start().catch(() => {
  document.getElementById('app').textContent = 'SSO 启动失败。请确认认证中心（9090）和系统 A 后端（8080）已启动，然后刷新页面。'
})
