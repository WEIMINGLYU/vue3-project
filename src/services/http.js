import axios from 'axios'
import { oidcEnabled, getOidcToken } from './oidc'

import { appConfig } from '@/config/env'
import { useAuthStore } from '@/stores/auth'
import { useTenantStore } from '@/stores/tenant'

export const http = axios.create({
  baseURL: appConfig.apiBaseUrl,
  timeout: 15000,
})

http.interceptors.request.use(async (config) => {
  const authStore = useAuthStore()
  const tenantStore = useTenantStore()

  if (oidcEnabled) {
    config.headers.Authorization = `Bearer ${await getOidcToken()}`
  } else if (authStore.accessToken) {
    config.headers.Authorization = `Bearer ${authStore.accessToken}`
  }

  if (tenantStore.currentTenantId) {
    config.headers[appConfig.tenantHeader] = tenantStore.currentTenantId
  }

  return config
})

http.interceptors.response.use(
  (response) => response,
  (error) => {
    const authStore = useAuthStore()

    if (error.response?.status === 401) {
      authStore.clearSession()
    }

    return Promise.reject(error)
  },
)
