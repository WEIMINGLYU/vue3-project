<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'

import { appConfig } from '@/config/env'
import { oidcEnabled, logoutOidc } from '@/services/oidc'
import { useAuthStore } from '@/stores/auth'
import { useTenantStore } from '@/stores/tenant'

const router = useRouter()
const authStore = useAuthStore()
const tenantStore = useTenantStore()

const canManageUsers = computed(() => import.meta.env.VITE_USER_MANAGEMENT === 'true' && authStore.user?.roles?.includes('ADMIN'))
const userRoles = computed(() => authStore.user?.roles?.join(' / ') || '未分配角色')

const onTenantChange = (event) => {
  tenantStore.setCurrentTenant(event.target.value)
}

const logout = async () => {
  authStore.clearSession()
  tenantStore.clear()
  if (oidcEnabled) return logoutOidc()
  await router.push('/login')
}
</script>

<template>
  <div class="shell">
    <aside class="shell__sidebar glass-panel">
      <div class="brand">
        <div class="brand__mark">TF</div>
        <div>
          <strong>{{ appConfig.appName }}</strong>
          <p>Spring Boot / SSO / SaaS 控制台</p>
        </div>
      </div>

      <nav class="nav">
        <a v-if="oidcEnabled" class="nav__item" href="http://127.0.0.1:5174/" target="_blank" rel="noopener">打开系统 B · 审阅工作台 ↗</a>
        <RouterLink class="nav__item" to="/overview">业务一览</RouterLink>
        <RouterLink v-if="canManageUsers" class="nav__item" to="/users">用户管理</RouterLink>
        <RouterLink class="nav__item" to="/system-status">系统状态</RouterLink>
      </nav>

      <div class="tenant-switcher card">
        <div class="field">
          <label for="tenantId">当前租户</label>
          <select id="tenantId" :value="tenantStore.currentTenantId" @change="onTenantChange">
            <option v-for="tenant in tenantStore.tenants" :key="tenant.id" :value="tenant.id">
              {{ tenant.name }}
            </option>
          </select>
        </div>
      </div>
    </aside>

    <section class="shell__content">
      <header class="shell__header glass-panel">
        <div>
          <p class="eyebrow">统一身份与租户上下文</p>
          <h1>业务运营控制台</h1>
        </div>

        <div class="shell__profile">
          <div>
            <strong>{{ authStore.user?.name || '未登录' }}</strong>
            <p>{{ userRoles }}</p>
          </div>
          <button class="btn btn-secondary" type="button" @click="logout">退出登录</button>
        </div>
      </header>

      <main class="page-shell shell__main">
        <router-view />
      </main>
    </section>
  </div>
</template>

<style scoped>
.shell {
  display: grid;
  grid-template-columns: 280px 1fr;
  min-height: 100vh;
  gap: 18px;
  padding: 18px;
}

.shell__sidebar {
  display: grid;
  align-content: start;
  gap: 20px;
  padding: 24px;
}

.brand {
  display: flex;
  gap: 14px;
  align-items: center;
}

.brand__mark {
  display: grid;
  place-items: center;
  width: 52px;
  height: 52px;
  color: #fff;
  background: linear-gradient(135deg, #0f766e, #f59e0b);
  border-radius: 16px;
  font-weight: 800;
  letter-spacing: 0.06em;
}

.brand p,
.shell__profile p,
.eyebrow {
  margin: 4px 0 0;
  color: var(--color-ink-soft);
}

.nav {
  display: grid;
  gap: 8px;
}

.nav__item {
  padding: 12px 14px;
  border-radius: 14px;
  font-weight: 700;
  color: var(--color-ink-soft);
}

.nav__item.router-link-active {
  color: #fff;
  background: linear-gradient(135deg, var(--color-primary), var(--color-primary-deep));
}

.tenant-switcher {
  padding: 16px;
}

.shell__content {
  min-width: 0;
}

.shell__header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  width: min(100% - 32px, var(--container-width));
  margin: 0 auto;
  padding: 22px 26px;
}

.shell__header h1 {
  margin: 6px 0 0;
  font-size: 30px;
}

.shell__profile {
  display: flex;
  align-items: center;
  gap: 14px;
}

.shell__main {
  padding: 22px 0 32px;
}

@media (max-width: 960px) {
  .shell {
    grid-template-columns: 1fr;
  }

  .shell__header {
    flex-direction: column;
    align-items: flex-start;
  }

  .shell__profile {
    width: 100%;
    justify-content: space-between;
  }
}
</style>
