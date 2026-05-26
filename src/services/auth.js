import { appConfig } from '@/config/env'
import { http } from '@/services/http'
import { mockApi } from '@/services/mock'

export const buildSsoLoginUrl = (tenantId) => {
  const callbackUrl = `${window.location.origin}/sso/callback`

  if (appConfig.useMockApi) {
    const mockUrl = new URL(callbackUrl)
    mockUrl.searchParams.set('code', 'mock-sso-code')

    if (tenantId) {
      mockUrl.searchParams.set('tenant', tenantId)
    }

    return mockUrl.toString()
  }

  const loginUrl = new URL(
    `${appConfig.apiBaseUrl}${appConfig.ssoLoginPath}`,
    window.location.origin,
  )

  loginUrl.searchParams.set('redirect_uri', callbackUrl)

  if (tenantId) {
    loginUrl.searchParams.set('tenant', tenantId)
  }

  return loginUrl.toString()
}

export const exchangeSsoCode = async ({ code, tenantId }) => {
  if (appConfig.useMockApi) {
    return mockApi.exchangeSsoCode({ code, tenantId })
  }

  const { data } = await http.post(appConfig.ssoExchangePath, {
    code,
    tenantId,
    redirectUri: `${window.location.origin}/sso/callback`,
  })

  return data
}

export const loginWithPassword = async ({ username, password, tenantId }) => {
  if (appConfig.useMockApi) {
    return mockApi.loginWithPassword({ username, password, tenantId })
  }

  const { data } = await http.post(appConfig.passwordLoginPath, {
    username,
    password,
    tenantId,
  })

  return data
}

export const fetchUserProfile = async () => {
  if (appConfig.useMockApi) {
    return mockApi.fetchProfile()
  }

  const { data } = await http.get(appConfig.userProfilePath)
  return data
}
