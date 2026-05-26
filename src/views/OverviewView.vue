<script setup>
import { computed, onMounted, watch } from 'vue'

import { useOverviewStore } from '@/stores/overview'
import { useTenantStore } from '@/stores/tenant'
import { exportOverviewToExcel, exportOverviewToPdf } from '@/utils/export'
import { formatCurrency, formatDateTime } from '@/utils/format'

const overviewStore = useOverviewStore()
const tenantStore = useTenantStore()

const summaryCards = computed(() => {
  const records = overviewStore.records
  const totalAmount = records.reduce((sum, row) => sum + Number(row.amount || 0), 0)

  return [
    { label: '当ページの受注件数', value: String(records.length).padStart(2, '0') },
    { label: '当ページの売上金額', value: formatCurrency(totalAmount) },
    { label: '現在のテナント', value: tenantStore.currentTenant?.name || '-' },
  ]
})

const totalPages = computed(() =>
  Math.max(1, Math.ceil(overviewStore.total / overviewStore.query.pageSize)),
)

const visiblePages = computed(() => {
  const current = overviewStore.query.page
  const total = totalPages.value

  if (total <= 7) {
    return Array.from({ length: total }, (_, index) => index + 1)
  }

  if (current <= 4) {
    return [1, 2, 3, 4, 5, 'ellipsis-right', total]
  }

  if (current >= total - 3) {
    return [1, 'ellipsis-left', total - 4, total - 3, total - 2, total - 1, total]
  }

  return [1, 'ellipsis-left', current - 1, current, current + 1, 'ellipsis-right', total]
})

const search = async () => {
  await overviewStore.load({ page: 1, tenantId: tenantStore.currentTenantId })
}

const reset = async () => {
  overviewStore.query.keyword = ''
  overviewStore.query.status = 'ALL'
  await search()
}

const changePage = async (nextPage) => {
  await overviewStore.load({ page: nextPage, tenantId: tenantStore.currentTenantId })
}

const downloadExcel = () => exportOverviewToExcel(overviewStore.records)
const downloadPdf = () => exportOverviewToPdf(overviewStore.records)

watch(
  () => tenantStore.currentTenantId,
  async (tenantId) => {
    if (tenantId) {
      await overviewStore.load({ page: 1, tenantId })
    }
  },
)

onMounted(async () => {
  if (tenantStore.currentTenantId) {
    await overviewStore.load({ tenantId: tenantStore.currentTenantId })
  }
})
</script>

<template>
  <section class="overview">
    <div class="overview__hero card">
      <div>
        <p class="eyebrow">マルチテナントデータビュー</p>
        <h2>業務一覧とエクスポートセンター</h2>
        <p class="overview__subtext">
          現在のテナントコンテキストに紐づくデータを表示します。テナント切替後、`X-Tenant-ID` は
          Spring Boot へ自動送信されます。
        </p>
      </div>

      <div class="overview__actions">
        <button class="btn btn-secondary" type="button" @click="downloadExcel">Excel をダウンロード</button>
        <button class="btn btn-secondary" type="button" @click="downloadPdf">PDF をダウンロード</button>
      </div>
    </div>

    <div class="overview__stats">
      <article v-for="item in summaryCards" :key="item.label" class="card stat-card">
        <span>{{ item.label }}</span>
        <strong>{{ item.value }}</strong>
      </article>
    </div>

    <section class="card filters">
      <div class="field">
        <label for="keyword">キーワード</label>
        <input
          id="keyword"
          v-model="overviewStore.query.keyword"
          placeholder="受注番号 / 取引先名"
          type="text"
        />
      </div>

      <div class="field">
        <label for="status">ステータス</label>
        <select id="status" v-model="overviewStore.query.status">
          <option value="ALL">すべて</option>
          <option value="ACTIVE">完了</option>
          <option value="PENDING">処理中</option>
          <option value="BLOCKED">保留</option>
        </select>
      </div>

      <div class="filters__actions">
        <button class="btn btn-primary" type="button" @click="search">検索</button>
        <button class="btn btn-secondary" type="button" @click="reset">リセット</button>
      </div>
    </section>

    <section class="card table-card">
      <header class="table-card__header">
        <div>
          <h3>受注一覧</h3>
          <p>ページング、絞り込み、現在の表データのエクスポートに対応しています。</p>
        </div>
        <span v-if="overviewStore.loading">読み込み中...</span>
      </header>

      <div class="table-wrap">
        <table class="data-table">
          <thead>
            <tr>
              <th>受注番号</th>
              <th>取引先</th>
              <th>ステータス</th>
              <th>金額</th>
              <th>更新日時</th>
              <th>テナント</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="row in overviewStore.records" :key="row.id">
              <td>{{ row.orderNo }}</td>
              <td>{{ row.customerName }}</td>
              <td>
                <span
                  class="status-pill"
                  :class="{
                    active: row.status === 'ACTIVE',
                    pending: row.status === 'PENDING',
                    blocked: row.status === 'BLOCKED',
                  }"
                >
                  {{ row.statusLabel }}
                </span>
              </td>
              <td>{{ formatCurrency(row.amount) }}</td>
              <td>{{ formatDateTime(row.updatedAt) }}</td>
              <td>{{ row.tenantName }}</td>
            </tr>
            <tr v-if="!overviewStore.records.length && !overviewStore.loading">
              <td class="table-empty" colspan="6">条件に一致するデータはありません。</td>
            </tr>
          </tbody>
        </table>
      </div>

      <footer class="pagination">
        <span>全 {{ overviewStore.total }} 件</span>
        <div class="pagination__actions">
          <button
            class="btn btn-secondary"
            type="button"
            :disabled="overviewStore.query.page <= 1"
            @click="changePage(overviewStore.query.page - 1)"
          >
            前へ
          </button>
          <div class="pagination__pages">
            <template v-for="page in visiblePages" :key="page">
              <span v-if="String(page).startsWith('ellipsis')" class="pagination__ellipsis">...</span>
              <button
                v-else
                class="pagination__page"
                :class="{ 'is-active': overviewStore.query.page === page }"
                type="button"
                @click="changePage(page)"
              >
                {{ page }}
              </button>
            </template>
          </div>
          <button
            class="btn btn-secondary"
            type="button"
            :disabled="overviewStore.query.page * overviewStore.query.pageSize >= overviewStore.total"
            @click="changePage(overviewStore.query.page + 1)"
          >
            次へ
          </button>
        </div>
      </footer>
    </section>
  </section>
</template>

<style scoped>
.overview {
  display: grid;
  gap: 18px;
}

.overview__hero {
  display: flex;
  justify-content: space-between;
  gap: 24px;
  padding: 24px;
}

.overview__hero h2,
.table-card h3 {
  margin: 6px 0 8px;
}

.overview__subtext,
.table-card p {
  margin: 0;
  color: var(--color-ink-soft);
}

.overview__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  align-items: flex-start;
}

.overview__stats {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px;
}

.stat-card {
  display: grid;
  gap: 10px;
  padding: 18px 20px;
}

.stat-card span {
  color: var(--color-ink-soft);
}

.stat-card strong {
  font-size: 28px;
}

.filters {
  display: grid;
  grid-template-columns: 1.2fr 0.8fr auto;
  gap: 16px;
  padding: 20px;
}

.filters__actions {
  display: flex;
  gap: 10px;
  align-items: end;
}

.table-card {
  padding: 20px;
}

.table-card__header,
.pagination {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
}

.table-wrap {
  overflow: auto;
  margin: 18px 0;
}

.data-table {
  width: 100%;
  border-collapse: collapse;
}

.data-table th,
.data-table td {
  padding: 14px;
  border-bottom: 1px solid var(--color-border);
  text-align: left;
}

.data-table th {
  color: var(--color-ink-soft);
  font-size: 12px;
  text-transform: uppercase;
  letter-spacing: 0.06em;
}

.table-empty {
  padding: 40px;
  text-align: center;
  color: var(--color-ink-soft);
}

.pagination__actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.pagination__pages {
  display: flex;
  align-items: center;
  gap: 8px;
}

.pagination__page {
  min-width: 38px;
  height: 38px;
  padding: 0 10px;
  color: var(--color-ink);
  background: #fff;
  border: 1px solid var(--color-border);
  border-radius: 999px;
  font-weight: 700;
}

.pagination__page.is-active {
  color: #fff;
  background: linear-gradient(135deg, var(--color-primary), var(--color-primary-deep));
  border-color: transparent;
}

.pagination__ellipsis {
  color: var(--color-ink-soft);
  font-weight: 700;
}

@media (max-width: 960px) {
  .overview__hero,
  .filters,
  .table-card__header,
  .pagination {
    display: grid;
  }

  .overview__stats {
    grid-template-columns: 1fr;
  }
}
</style>
