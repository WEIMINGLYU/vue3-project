<script setup>
import { onMounted, ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'

import { exchangeSsoCode } from '@/services/auth'
import { useAuthStore } from '@/stores/auth'
import { useTenantStore } from '@/stores/tenant'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const tenantStore = useTenantStore()

const errorMessage = ref('')

onMounted(async () => {
  try {
    const token = route.query.token
    const code = route.query.code
    const tenantId = route.query.tenant || route.query.tenantId || ''

    if (token) {
      authStore.setSession({
        accessToken: token,
        refreshToken: route.query.refreshToken || '',
        expiresAt: Number(route.query.expiresAt || 0),
        user: null,
      })

      const profile = await authStore.refreshProfile()
      tenantStore.syncFromUser(profile)

      if (tenantId) {
        tenantStore.setCurrentTenant(String(tenantId))
      }

      await router.replace('/overview')
      return
    }

    if (!code) {
      throw new Error('SSO 回调中缺少 code 或 token 参数。')
    }

    const session = await exchangeSsoCode({
      code: String(code),
      tenantId: String(tenantId),
    })

    authStore.setSession(session)
    tenantStore.syncFromUser(session.user)

    if (session.tenantId) {
      tenantStore.setCurrentTenant(session.tenantId)
    }

    await router.replace('/overview')
  } catch (error) {
    errorMessage.value = error.message || 'SSO 登录失败，请检查后端回调与换票接口。'
  }
})
</script>

<template>
  <div class="callback glass-panel">
    <div v-if="!errorMessage">
      <h1>正在完成登录...</h1>
      <p>前端正在处理 SSO 回调并同步当前用户与租户上下文。</p>
    </div>

    <div v-else>
      <h1>登录失败</h1>
      <p>{{ errorMessage }}</p>
      <RouterLink class="btn btn-secondary" to="/login">返回登录页</RouterLink>
    </div>
  </div>
</template>

<style scoped>
.callback {
  display: grid;
  place-items: center;
  gap: 12px;
  width: min(100% - 32px, 720px);
  min-height: 260px;
  margin: 120px auto;
  padding: 36px;
  text-align: center;
}

.callback h1 {
  margin: 0 0 10px;
}

.callback p {
  margin: 0;
  color: var(--color-ink-soft);
}
</style>
