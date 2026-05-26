import { appConfig } from '@/config/env'
import { http } from '@/services/http'
import { mockApi } from '@/services/mock'

export const fetchOverview = async (params) => {
  if (appConfig.useMockApi) {
    return mockApi.fetchOverview(params)
  }

  const { data } = await http.get(appConfig.overviewPath, { params })
  return data
}
