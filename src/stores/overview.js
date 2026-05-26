import { ref } from 'vue'
import { defineStore } from 'pinia'

import { fetchOverview } from '@/services/overview'

export const useOverviewStore = defineStore('overview', () => {
  const records = ref([])
  const total = ref(0)
  const loading = ref(false)

  const query = ref({
    keyword: '',
    status: 'ALL',
    page: 1,
    pageSize: 10,
    tenantId: '',
  })

  const load = async (extra = {}) => {
    loading.value = true
    query.value = { ...query.value, ...extra }

    try {
      const data = await fetchOverview(query.value)
      records.value = data.records || []
      total.value = data.total || 0
    } finally {
      loading.value = false
    }
  }

  return {
    load,
    loading,
    query,
    records,
    total,
  }
})
