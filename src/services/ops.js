import { appConfig } from '@/config/env'
import { http } from '@/services/http'
import { mockApi } from '@/services/mock'

export const fetchSystemStatus = async () => {
  if (appConfig.useMockApi) {
    return mockApi.fetchSystemStatus()
  }

  const { data } = await http.get(appConfig.systemStatusPath)
  return data
}

export const triggerTestAlert = async () => {
  if (appConfig.useMockApi) {
    return mockApi.triggerTestAlert()
  }

  await http.post(appConfig.testAlertPath)
}
