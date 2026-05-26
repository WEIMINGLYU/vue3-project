<script setup>
import { computed, onMounted, ref } from 'vue'

import { fetchSystemStatus, triggerTestAlert } from '@/services/ops'
import { formatDateTime } from '@/utils/format'

const loading = ref(false)
const actionLoading = ref(false)
const error = ref('')
const status = ref(null)

const statusClass = computed(() => {
  const value = status.value?.status
  return value === 'UP' ? 'ok' : value === 'WARN' ? 'warn' : 'danger'
})

const uptimeText = computed(() => {
  const ms = Number(status.value?.metrics?.uptimeMs || 0)
  const hours = Math.floor(ms / 1000 / 60 / 60)
  const minutes = Math.floor((ms / 1000 / 60) % 60)
  return `${hours}h ${minutes}m`
})

const load = async () => {
  loading.value = true
  error.value = ''
  try {
    status.value = await fetchSystemStatus()
  } catch (err) {
    error.value = err.response?.data?.message || err.message || '系统状态加载失败'
  } finally {
    loading.value = false
  }
}

const testAlert = async () => {
  actionLoading.value = true
  error.value = ''
  try {
    await triggerTestAlert()
    await load()
  } catch (err) {
    error.value = err.response?.data?.message || err.message || '测试报警触发失败'
  } finally {
    actionLoading.value = false
  }
}

onMounted(load)
</script>

<template>
  <section class="status-page">
    <header class="status-hero card">
      <div>
        <p class="eyebrow">运行状态 / 错误日志 / 报警中心</p>
        <h2>系统状态监控</h2>
        <p>查看后端、数据库、Redis、错误日志和报警事件，适合作为商业系统运维入口。</p>
      </div>
      <div class="status-hero__actions">
        <button class="btn btn-secondary" type="button" :disabled="loading" @click="load">刷新</button>
        <button class="btn btn-primary" type="button" :disabled="actionLoading" @click="testAlert">
          触发测试报警
        </button>
      </div>
    </header>

    <p v-if="error" class="error-banner">{{ error }}</p>

    <div class="status-grid">
      <article class="card status-card">
        <span>总体状态</span>
        <strong :class="statusClass">{{ status?.status || (loading ? '加载中' : '-') }}</strong>
      </article>
      <article class="card status-card">
        <span>运行时长</span>
        <strong>{{ uptimeText }}</strong>
      </article>
      <article class="card status-card">
        <span>堆内存</span>
        <strong>{{ status?.metrics?.heapUsedMb || 0 }} / {{ status?.metrics?.heapMaxMb || 0 }} MB</strong>
      </article>
      <article class="card status-card">
        <span>近一小时错误</span>
        <strong>{{ status?.metrics?.errorCountLastHour || 0 }}</strong>
      </article>
    </div>

    <section class="card panel">
      <header class="panel__header">
        <h3>组件健康</h3>
        <span>{{ status?.checkedAt ? formatDateTime(status.checkedAt) : '-' }}</span>
      </header>
      <div class="component-list">
        <article v-for="item in status?.components || []" :key="item.name" class="component-row">
          <div>
            <strong>{{ item.name }}</strong>
            <p>{{ item.detail }}</p>
          </div>
          <span class="badge" :class="item.status === 'UP' ? 'ok' : 'danger'">{{ item.status }}</span>
        </article>
      </div>
    </section>

    <section class="card panel">
      <header class="panel__header">
        <h3>错误日志</h3>
        <span>最近 20 条</span>
      </header>
      <div class="table-wrap">
        <table class="data-table">
          <thead>
            <tr>
              <th>时间</th>
              <th>来源</th>
              <th>级别</th>
              <th>信息</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="log in status?.errorLogs || []" :key="log.id">
              <td>{{ formatDateTime(log.createdAt) }}</td>
              <td>{{ log.source }}</td>
              <td><span class="badge danger">{{ log.level }}</span></td>
              <td>{{ log.message }}</td>
            </tr>
            <tr v-if="!status?.errorLogs?.length">
              <td class="table-empty" colspan="4">暂无错误日志。</td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <section class="card panel">
      <header class="panel__header">
        <h3>报警事件</h3>
        <span>Webhook / 企业通知预留</span>
      </header>
      <div class="alert-list">
        <article v-for="alert in status?.alerts || []" :key="alert.id" class="alert-row">
          <div>
            <strong>{{ alert.title }}</strong>
            <p>{{ alert.message }}</p>
            <small>{{ formatDateTime(alert.createdAt) }}</small>
          </div>
          <span class="badge" :class="alert.severity === 'HIGH' ? 'danger' : 'warn'">
            {{ alert.severity }}
          </span>
        </article>
        <p v-if="!status?.alerts?.length" class="empty-text">暂无报警事件。</p>
      </div>
    </section>
  </section>
</template>

<style scoped>
.status-page {
  display: grid;
  gap: 18px;
}

.status-hero {
  display: flex;
  justify-content: space-between;
  gap: 18px;
  align-items: center;
  padding: 26px;
}

.status-hero h2 {
  margin: 4px 0 8px;
  font-size: 28px;
}

.status-hero p {
  margin: 0;
  color: var(--color-ink-soft);
}

.status-hero__actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.status-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}

.status-card {
  display: grid;
  gap: 10px;
  padding: 20px;
}

.status-card span,
.panel__header span,
.component-row p,
.alert-row p,
.alert-row small,
.empty-text {
  color: var(--color-ink-soft);
}

.status-card strong {
  font-size: 24px;
}

.panel {
  padding: 22px;
}

.panel__header {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: center;
  margin-bottom: 14px;
}

.panel__header h3 {
  margin: 0;
}

.component-list,
.alert-list {
  display: grid;
  gap: 10px;
}

.component-row,
.alert-row {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: center;
  padding: 14px 0;
  border-top: 1px solid rgba(15, 23, 42, 0.08);
}

.component-row p,
.alert-row p {
  margin: 4px 0 0;
}

.badge {
  display: inline-flex;
  align-items: center;
  min-height: 28px;
  padding: 4px 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 800;
}

.ok {
  color: #047857;
  background: #d1fae5;
}

.warn {
  color: #92400e;
  background: #fef3c7;
}

.danger {
  color: #b91c1c;
  background: #fee2e2;
}

.error-banner {
  margin: 0;
  padding: 12px 14px;
  border-radius: 12px;
  color: #b91c1c;
  background: #fee2e2;
}

@media (max-width: 960px) {
  .status-hero {
    align-items: flex-start;
    flex-direction: column;
  }

  .status-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .status-grid {
    grid-template-columns: 1fr;
  }

  .component-row,
  .alert-row,
  .panel__header {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
