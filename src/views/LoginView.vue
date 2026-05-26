<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'

import { loginWithPassword } from '@/services/auth'
import { useAuthStore } from '@/stores/auth'
import { useTenantStore } from '@/stores/tenant'
import { storage } from '@/utils/storage'

const REMEMBER_KEY = 'tenantflow-remember-login'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const tenantStore = useTenantStore()

const username = ref('alex.chen@example.com')
const password = ref('')
const rememberPassword = ref(false)
const selectedTenant = ref(tenantStore.currentTenantId || tenantStore.tenants[0]?.id || '')
const loading = ref(false)
const errorMessage = ref('')

const loginHint = computed(() =>
  route.query.redirect ? '登录后会自动返回你刚刚访问的业务页面。' : '请输入账号密码进入系统。',
)

const submitLogin = async () => {
  if (!username.value.trim() || !password.value) {
    errorMessage.value = '请输入用户名和密码。'
    return
  }

  loading.value = true
  errorMessage.value = ''

  try {
    const session = await loginWithPassword({
      username: username.value.trim(),
      password: password.value,
      tenantId: selectedTenant.value,
    })

    authStore.setSession(session)
    tenantStore.syncFromUser(session.user)
    tenantStore.setCurrentTenant(session.tenantId)

    if (rememberPassword.value) {
      storage.set(REMEMBER_KEY, {
        username: username.value.trim(),
        password: password.value,
        rememberPassword: true,
      })
    } else {
      storage.remove(REMEMBER_KEY)
    }

    await router.push(route.query.redirect || '/overview')
  } catch (error) {
    errorMessage.value = error.response?.data?.message || error.message || '登录失败，请检查用户名和密码。'
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  const remembered = storage.get(REMEMBER_KEY, null)
  if (remembered?.rememberPassword) {
    username.value = remembered.username || username.value
    password.value = remembered.password || ''
    rememberPassword.value = true
  }
})
</script>

<template>
  <div class="login">
    <section class="login__hero">
      <div class="login__copy">
        <span class="login__eyebrow">TenantFlow Console</span>
        <h1>企业运营控制台</h1>
        <p>
          使用账号密码登录后，可以访问租户业务数据、权限体系、系统状态、错误日志和报警事件。
        </p>
      </div>

      <form class="login__panel glass-panel" @submit.prevent="submitLogin">
        <h2>账号登录</h2>
        <p>{{ loginHint }}</p>

        <div class="field">
          <label for="username">用户名</label>
          <input
            id="username"
            v-model="username"
            autocomplete="username"
            placeholder="alex.chen@example.com"
            type="text"
          />
        </div>

        <div class="field">
          <label for="password">密码</label>
          <input
            id="password"
            v-model="password"
            autocomplete="current-password"
            placeholder="请输入密码"
            type="password"
          />
        </div>

        <div class="field" v-if="tenantStore.tenants.length">
          <label for="loginTenant">登录租户</label>
          <select id="loginTenant" v-model="selectedTenant">
            <option v-for="tenant in tenantStore.tenants" :key="tenant.id" :value="tenant.id">
              {{ tenant.name }}
            </option>
          </select>
        </div>

        <label class="remember-row" for="rememberPassword">
          <input id="rememberPassword" v-model="rememberPassword" type="checkbox" />
          <span>保存密码</span>
        </label>

        <p v-if="errorMessage" class="login__error">{{ errorMessage }}</p>

        <button class="btn btn-primary login__action" type="submit" :disabled="loading">
          {{ loading ? '登录中...' : '登录' }}
        </button>

        <div class="login__notes">
          <strong>演示账号</strong>
          <p>用户名：`alex.chen@example.com`，密码：`admin123`。</p>
        </div>
      </form>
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

.remember-row {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  width: fit-content;
  color: var(--color-ink-soft);
  font-weight: 700;
}

.remember-row input {
  width: 16px;
  height: 16px;
}

.login__error {
  padding: 10px 12px;
  color: #b91c1c;
  background: #fee2e2;
  border-radius: 10px;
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
