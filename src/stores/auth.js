import { computed, ref } from 'vue'
import { defineStore } from 'pinia'

import { fetchUserProfile } from '@/services/auth'
import { storage } from '@/utils/storage'
import { oidcEnabled, oidc } from '@/services/oidc'

const STORAGE_KEY = 'tenantflow-auth'

export const useAuthStore = defineStore('auth', () => {
  const accessToken = ref('')
  const refreshToken = ref('')
  const expiresAt = ref(0)
  const user = ref(null)

  const isAuthenticated = computed(
    () => oidcEnabled ? Boolean(oidc?.authenticated) : Boolean(accessToken.value) && (!expiresAt.value || expiresAt.value > Date.now()),
  )

  const bootstrap = () => {
    const session = storage.get(STORAGE_KEY, {})

    accessToken.value = session.accessToken || ''
    refreshToken.value = session.refreshToken || ''
    expiresAt.value = session.expiresAt || 0
    user.value = session.user || null
  }

  const persist = () => {
    if (oidcEnabled) return // OIDC tokens stay in memory, not localStorage.
    storage.set(STORAGE_KEY, {
      accessToken: accessToken.value,
      refreshToken: refreshToken.value,
      expiresAt: expiresAt.value,
      user: user.value,
    })
  }

  const setSession = (session) => {
    accessToken.value = session.accessToken || ''
    refreshToken.value = session.refreshToken || ''
    expiresAt.value = session.expiresAt || 0
    user.value = session.user || null
    persist()
  }

  const clearSession = () => {
    accessToken.value = ''
    refreshToken.value = ''
    expiresAt.value = 0
    user.value = null
    storage.remove(STORAGE_KEY)
  }

  const refreshProfile = async () => {
    if (!accessToken.value) {
      return null
    }

    const profile = await fetchUserProfile()
    user.value = profile
    persist()
    return profile
  }

  return {
    accessToken,
    bootstrap,
    clearSession,
    expiresAt,
    isAuthenticated,
    refreshProfile,
    refreshToken,
    setSession,
    user,
  }
})
