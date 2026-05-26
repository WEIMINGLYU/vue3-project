<script setup>
import { computed, ref } from 'vue'
import { useRoute } from 'vue-router'

import { buildSsoLoginUrl } from '@/services/auth'
import { useTenantStore } from '@/stores/tenant'

const route = useRoute()
const tenantStore = useTenantStore()
const selectedTenant = ref(tenantStore.currentTenantId || tenantStore.tenants[0]?.id || '')

const loginHint = computed(() =>
  route.query.redirect
    ? '登录后会自动返回你刚刚访问的业务页面。'
    : '通过企业 SSO 登录后，前端会自动携带租户头和访问令牌请求 Spring Boot 接口。',
)

const startLogin = () => {
  window.location.href = buildSsoLoginUrl(selectedTenant.value)
}
</script>

<template>
  <div class="login">
    <section class="login__hero">
      <div class="login__copy">
        <span class="login__eyebrow">Vue 3 Enterprise Starter</span>
        <h1>面向 Spring Boot 的 SaaS 前端骨架</h1>
        <p>
          已预置统一登录、租户上下文、接口拦截和导出能力。后端只要按约定返回用户、令牌和业务数据，前端即可直接联通。
        </p>
      </div>

      <div class="login__panel glass-panel">
        <h2>单点登录</h2>
        <p>{{ loginHint }}</p>

        <div class="field" v-if="tenantStore.tenants.length">
          <label for="loginTenant">登录租户</label>
          <select id="loginTenant" v-model="selectedTenant">
            <option v-for="tenant in tenantStore.tenants" :key="tenant.id" :value="tenant.id">
              {{ tenant.name }}
            </option>
          </select>
        </div>

        <button class="btn btn-primary login__action" type="button" @click="startLogin">
          通过 SSO 登录
        </button>

        <div class="login__notes">
          <strong>后端对接约定</strong>
          <p>登录入口：`/auth/sso/login`，回调换票：`/auth/sso/exchange`，用户信息：`/auth/me`。</p>
        </div>
      </div>
    </section>
  </div>
</template>

<style scoped>
.login {
  display: grid;
  min-height: 100vh;
  padding: 24px;
}

.login__hero {
  display: grid;
  grid-template-columns: 1.2fr 0.8fr;
  gap: 24px;
  width: min(100%, 1180px);
  margin: auto;
}

.login__copy,
.login__panel {
  padding: 36px;
}

.login__copy {
  display: grid;
  align-content: center;
  gap: 20px;
}

.login__eyebrow {
  display: inline-flex;
  width: fit-content;
  padding: 8px 12px;
  color: var(--color-primary-deep);
  background: rgba(15, 118, 110, 0.1);
  border-radius: 999px;
  font-weight: 700;
}

.login__copy h1 {
  margin: 0;
  font-size: clamp(40px, 6vw, 64px);
  line-height: 1.04;
}

.login__copy p,
.login__panel p {
  margin: 0;
  color: var(--color-ink-soft);
  font-size: 16px;
}

.login__panel {
  display: grid;
  align-content: center;
  gap: 18px;
}

.login__panel h2 {
  margin: 0;
  font-size: 28px;
}

.login__action {
  width: 100%;
}

.login__notes {
  padding: 14px;
  background: var(--color-surface-muted);
  border-radius: var(--radius-md);
}

@media (max-width: 960px) {
  .login__hero {
    grid-template-columns: 1fr;
  }

  .login__copy,
  .login__panel {
    padding: 28px;
  }
}
</style>
