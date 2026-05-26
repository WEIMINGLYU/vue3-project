import { computed, ref } from 'vue'
import { defineStore } from 'pinia'

import { storage } from '@/utils/storage'

const STORAGE_KEY = 'tenantflow-tenant'

export const useTenantStore = defineStore('tenant', () => {
  const currentTenantId = ref('')
  const tenants = ref([])

  const currentTenant = computed(
    () => tenants.value.find((tenant) => tenant.id === currentTenantId.value) || null,
  )

  const bootstrap = (user) => {
    const persisted = storage.get(STORAGE_KEY, {})

    tenants.value = user?.tenants || persisted.tenants || []
    currentTenantId.value =
      persisted.currentTenantId ||
      user?.tenants?.[0]?.id ||
      tenants.value[0]?.id ||
      ''
  }

  const syncFromUser = (user) => {
    tenants.value = user?.tenants || []

    if (!tenants.value.some((tenant) => tenant.id === currentTenantId.value)) {
      currentTenantId.value = tenants.value[0]?.id || ''
    }

    persist()
  }

  const setCurrentTenant = (tenantId) => {
    currentTenantId.value = tenantId
    persist()
  }

  const persist = () => {
    storage.set(STORAGE_KEY, {
      currentTenantId: currentTenantId.value,
      tenants: tenants.value,
    })
  }

  const clear = () => {
    currentTenantId.value = ''
    tenants.value = []
    storage.remove(STORAGE_KEY)
  }

  return {
    bootstrap,
    clear,
    currentTenant,
    currentTenantId,
    persist,
    setCurrentTenant,
    syncFromUser,
    tenants,
  }
})
