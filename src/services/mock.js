const tenants = [
  { id: 'tenant-a', name: '東日本事業部' },
  { id: 'tenant-b', name: '海外チャネル本部' },
]

const users = {
  id: 'u-1001',
  name: 'Alex Chen',
  email: 'alex.chen@example.com',
  roles: ['ADMIN', 'ANALYST'],
  tenants,
}

const orderSeeds = [
  ['ソニック商事', 'ACTIVE', 14800.5],
  ['青空ロジスティクス', 'PENDING', 38600],
  ['未来テクノロジー', 'BLOCKED', 9200.35],
  ['北辰製作所', 'ACTIVE', 72150],
  ['桜ネット販売', 'PENDING', 15660],
  ['日の出流通', 'ACTIVE', 51800.8],
  ['オリオン電子', 'ACTIVE', 28420.45],
  ['山手メディカル', 'PENDING', 19440],
  ['白樺フーズ', 'BLOCKED', 8760.2],
  ['新星パートナーズ', 'ACTIVE', 63550.9],
]

const buildRows = (tenantId) =>
  Array.from({ length: 100 }, (_, index) => {
    const [customerName, status, amount] = orderSeeds[index % orderSeeds.length]
    const serial = String(index + 1).padStart(3, '0')

    return {
      id: `${tenantId}-${index + 1}`,
      orderNo: `受注-${new Date().getFullYear()}${String((index % 12) + 1).padStart(2, '0')}-${serial}`,
      customerName,
      status,
      statusLabel:
        status === 'ACTIVE' ? '完了' : status === 'PENDING' ? '処理中' : '保留',
      amount: Number(amount) + index * 135.75,
      updatedAt: new Date(Date.now() - index * 1000 * 60 * 47).toISOString(),
      tenantId,
      tenantName: tenants.find((item) => item.id === tenantId)?.name || tenantId,
    }
  })

export const mockApi = {
  async exchangeSsoCode({ code, tenantId }) {
    return {
      accessToken: `mock-token-${code || 'demo'}`,
      refreshToken: 'mock-refresh-token',
      expiresAt: Date.now() + 1000 * 60 * 60,
      tenantId: tenantId || tenants[0].id,
      user: users,
    }
  },
  async loginWithPassword({ username, password, tenantId }) {
    if (!username || !password) {
      throw new Error('用户名和密码不能为空')
    }

    return {
      accessToken: `mock-token-password-${Date.now()}`,
      refreshToken: 'mock-refresh-token',
      expiresAt: Date.now() + 1000 * 60 * 60,
      tenantId: tenantId || tenants[0].id,
      user: users,
    }
  },
  async fetchProfile() {
    return users
  },
  async fetchOverview({ tenantId, keyword = '', status = 'ALL', page = 1, pageSize = 10 }) {
    let rows = buildRows(tenantId || tenants[0].id)

    if (keyword) {
      rows = rows.filter(
        (row) => row.orderNo.includes(keyword) || row.customerName.includes(keyword),
      )
    }

    if (status !== 'ALL') {
      rows = rows.filter((row) => row.status === status)
    }

    const total = rows.length
    const start = (page - 1) * pageSize

    return {
      records: rows.slice(start, start + pageSize),
      total,
      page,
      pageSize,
    }
  },
  async fetchSystemStatus() {
    return {
      status: 'UP',
      checkedAt: new Date().toISOString(),
      metrics: {
        uptimeMs: 3600 * 1000 * 6,
        heapUsedMb: 184,
        heapMaxMb: 1024,
        errorCountLastHour: 1,
      },
      components: [
        { name: 'Spring Boot', status: 'UP', detail: 'API runtime' },
        { name: 'Database', status: 'UP', detail: 'JPA/Flyway schema validated' },
        { name: 'Redis', status: 'UP', detail: 'PONG' },
      ],
      errorLogs: [
        {
          id: 'log-error-1',
          level: 'ERROR',
          source: 'PAYMENT',
          message: '示例错误：第三方支付网关响应超时。',
          createdAt: new Date().toISOString(),
        },
      ],
      alerts: [
        {
          id: 'alert-demo-1',
          severity: 'MEDIUM',
          title: '示例报警',
          message: '检测到错误日志，请检查业务链路和通知配置。',
          acknowledged: false,
          createdAt: new Date().toISOString(),
        },
      ],
    }
  },
  async triggerTestAlert() {
    return undefined
  },
}
