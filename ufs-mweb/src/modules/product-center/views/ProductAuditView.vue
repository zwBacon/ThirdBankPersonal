<script setup lang="ts">
// [重写] P15 审计日志（PAGE_SPEC v1.0.2 P15 / API_CONTRACT v1.0.3 §3.20）
// 变更（v2.0.0）：
//   ① 删除 mock-modal-overlay → 统一用 Modal.vue
//   ② 操作类型 Tab 数字来自 typeCount
//   ③ 字典化：OPERATION_TYPE / SOURCE_CHANNEL / RESULT_FLAG
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useTable } from '@/composables/useTable'
import { useDict } from '@/composables/useDict'
import { useMessage } from '@/composables/useMessage'
import { auditApi } from '@/modules/product-center/api/product-center'
import type { AuditLog } from '@/modules/product-center/types/audit'
import type { AppError } from '@/types/api'
import DataTable, { type Column } from '@/components/aurum/DataTable.vue'
import Pagination from '@/components/Pagination.vue'
import Modal from '@/components/Modal.vue'
import DictSelect from '@/components/DictSelect.vue'
import StatusTag, { type StatusTheme } from '@/components/aurum/StatusTag.vue'
import { formatDateTime } from '@/utils/format'

const router = useRouter()
const { error: toastError } = useMessage()

const operationDict = useDict('OPERATION_TYPE')
const sourceDict = useDict('SOURCE_CHANNEL')
const resultDict = useDict('RESULT_FLAG')

/* ==================== 列表 ==================== */
const { rows, total, pageNum, pageSize, loading, error, query, load, search } =
  useTable<AuditLog, {
    operationType: string
    resultFlag: string
    keyword: string
    operatorName: string
    dateStart: string
    dateEnd: string
  }>({
    initialQuery: {
      operationType: '',
      resultFlag: '',
      keyword: '',
      operatorName: '',
      dateStart: '',
      dateEnd: '',
    },
    fetcher: (q) =>
      auditApi.page({
        pageNum: q.pageNum,
        pageSize: q.pageSize,
        operationType: q.operationType || undefined,
        resultFlag: q.resultFlag || undefined,
        keyword: q.keyword || undefined,
      }),
  })

/* ==================== 类型计数 ==================== */
const typeCount = ref<Record<string, string>>({})

async function loadTypeCount() {
  try {
    const res = await auditApi.typeCount()
    typeCount.value = res.data.counts ?? {}
  } catch {
    typeCount.value = {}
  }
}

const typeTabs = computed(() => [
  { key: '', label: '全部', count: typeCount.value['ALL'] || String(total.value) },
  { key: 'CREATE', label: '新建', count: typeCount.value['CREATE'] || '0' },
  { key: 'UPDATE', label: '修改', count: typeCount.value['UPDATE'] || '0' },
  { key: 'DELETE', label: '删除', count: typeCount.value['DELETE'] || '0' },
  { key: 'ON_SHELF', label: '上架', count: typeCount.value['ON_SHELF'] || '0' },
  { key: 'OFF_SHELF', label: '下架', count: typeCount.value['OFF_SHELF'] || '0' },
  { key: 'RATE_CHANGE', label: '利率变更', count: typeCount.value['RATE_CHANGE'] || '0' },
  { key: 'EXPORT', label: '导出', count: typeCount.value['EXPORT'] || '0' },
])

function changeType(key: string) {
  query.operationType = key
  pageNum.value = 1
  load()
}

/* ==================== 表格列 ==================== */
const columns: Column[] = [
  { key: 'createdAt', title: '操作时间', width: 170, slot: true },
  { key: 'operatorName', title: '操作人', width: 100 },
  { key: 'bizModule', title: '模块', width: 100 },
  { key: 'operationType', title: '操作类型', width: 100, slot: true },
  { key: 'operationDesc', title: '操作内容' },
  { key: 'resultFlag', title: '结果', width: 80, slot: true },
  { key: 'actions', title: '详情', width: 90, slot: true },
]

function resultTheme(flag: string): StatusTheme {
  return flag === 'SUCCESS' ? 'success' : 'danger'
}

/* ==================== 详情弹窗 ==================== */
const showDetailModal = ref(false)
const currentLog = ref<AuditLog | null>(null)
const detailLoading = ref(false)

async function openDetail(row: AuditLog) {
  detailLoading.value = true
  currentLog.value = null
  showDetailModal.value = true
  try {
    const res = await auditApi.detail(row.id)
    currentLog.value = res.data ?? null
  } catch (e) {
    toastError((e as Error).message || '加载详情失败')
  } finally {
    detailLoading.value = false
  }
}

/** 解析 changes（可能是字符串或对象） */
interface DiffItem {
  field: string
  from: string
  to: string
}
const parsedChanges = computed<DiffItem[]>(() => {
  const log = currentLog.value as (AuditLog & { changes?: unknown }) | null
  if (!log || !log.changes) return []
  let list: unknown = log.changes
  if (typeof list === 'string') {
    try {
      list = JSON.parse(list)
    } catch {
      return []
    }
  }
  if (!Array.isArray(list)) return []
  return list
    .filter((x): x is Record<string, unknown> => typeof x === 'object' && x !== null)
    .map((x) => ({
      field: String(x.field ?? ''),
      from: String(x.from ?? ''),
      to: String(x.to ?? ''),
    }))
})

/* ==================== 初始化 ==================== */
onMounted(() => {
  void loadTypeCount()
})
</script>

<template>
  <div class="au-page audit-view">
    <header class="au-page-header">
      <nav class="au-breadcrumb">
        <a class="au-breadcrumb-link" @click="router.push({ name: 'product-board' })">产品中心</a>
        <span class="au-breadcrumb-sep">›</span>
        <span class="au-breadcrumb-current">操作审计</span>
        <span class="au-breadcrumb-meta">共 {{ total }} 条</span>
      </nav>
    </header>

    <!-- 筛选 -->
    <form class="filter-bar" @submit.prevent="search">
      <input v-model="query.operatorName" class="filter-input" placeholder="操作人" />
      <DictSelect v-model="query.operationType" dict-code="OPERATION_TYPE" placeholder="全部类型" clearable />
      <DictSelect v-model="query.resultFlag" dict-code="RESULT_FLAG" placeholder="全部结果" clearable />
      <input v-model="query.keyword" class="filter-input" placeholder="关键字" />
      <input v-model="query.dateStart" class="filter-input" type="date" />
      <input v-model="query.dateEnd" class="filter-input" type="date" />
      <button class="au-btn-primary" type="submit">查询</button>
    </form>

    <!-- 类型 Tab -->
    <nav class="type-tabs">
      <button v-for="tab in typeTabs" :key="tab.key" class="type-tab"
        :class="{ active: query.operationType === tab.key }" type="button" @click="changeType(tab.key)">
        {{ tab.label }}<span class="type-tab__count">{{ tab.count }}</span>
      </button>
    </nav>

    <DataTable :loading="loading" :error="error" :columns="columns" :data="rows" empty-text="暂无审计日志" @retry="load">
      <template #cell-createdAt="{ row }">
        <span class="cell-mono">{{ formatDateTime(row.createdAt) }}</span>
      </template>
      <template #cell-operationType="{ row }">
        {{ operationDict.labelOf(row.operationType) || row.operationType }}
      </template>
      <template #cell-resultFlag="{ row }">
        <StatusTag :theme="resultTheme(row.resultFlag)">
          {{ resultDict.labelOf(row.resultFlag) || row.resultFlag }}
        </StatusTag>
      </template>
      <template #cell-actions="{ row }">
        <button class="link-btn" type="button" @click="openDetail(row)">查看详情</button>
      </template>
    </DataTable>

    <div class="pager-wrap">
      <Pagination v-model:page="pageNum" v-model:page-size="pageSize" :total="total" @change="load" />
    </div>

    <!-- 详情弹窗 -->
    <Modal v-model:open="showDetailModal" title="审计日志详情" width="680px">
      <div v-if="detailLoading" class="empty-hint">加载中…</div>
      <div v-else-if="currentLog" class="detail-content">
        <h3 class="detail-subtitle">基础信息</h3>
        <div class="info-grid">
          <div class="info-item"><span>日志编码</span><b>{{ currentLog.logCode }}</b></div>
          <div class="info-item"><span>操作时间</span><b>{{ formatDateTime(currentLog.createdAt) }}</b></div>
          <div class="info-item"><span>操作人</span><b>{{ currentLog.operatorName }}</b></div>
          <div class="info-item"><span>操作角色</span><b>{{ currentLog.operatorRole }}</b></div>
          <div class="info-item">
            <span>业务模块</span><b>{{ currentLog.bizModule }} / {{ currentLog.bizType }}</b>
          </div>
          <div class="info-item">
            <span>操作类型</span><b>{{ operationDict.labelOf(currentLog.operationType) || currentLog.operationType }}</b>
          </div>
          <div class="info-item full"><span>操作描述</span><b>{{ currentLog.operationDesc }}</b></div>
          <div class="info-item"><span>IP 地址</span><b>{{ currentLog.ipAddress }}</b></div>
          <div class="info-item">
            <span>来源渠道</span><b>{{ sourceDict.labelOf(currentLog.sourceChannel) || currentLog.sourceChannel }}</b>
          </div>
          <div class="info-item">
            <span>HTTP 方法</span><b>{{ currentLog.httpMethod }}</b>
          </div>
          <div class="info-item full"><span>请求 URI</span><b>{{ currentLog.requestUri }}</b></div>
          <div class="info-item full"><span>请求 ID</span><b>{{ currentLog.requestId }}</b></div>
          <div v-if="currentLog.errorMsg" class="info-item full">
            <span>错误信息</span><b class="text-danger">{{ currentLog.errorMsg }}</b>
          </div>
        </div>

        <template v-if="parsedChanges.length > 0">
          <h3 class="detail-subtitle">变更对比</h3>
          <table class="data-table">
            <thead>
              <tr>
                <th>字段</th>
                <th>原值</th>
                <th>新值</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="(d, idx) in parsedChanges" :key="idx">
                <td>{{ d.field }}</td>
                <td class="cell-old">{{ d.from || '—' }}</td>
                <td class="cell-new">{{ d.to || '—' }}</td>
              </tr>
            </tbody>
          </table>
        </template>
      </div>
    </Modal>
  </div>
</template>

<style scoped>
.audit-view {
  padding: 32px 36px 40px;
  max-width: 1400px;
}



.filter-bar {
  display: flex;
  gap: 10px;
  margin-bottom: 12px;
  flex-wrap: wrap;
}

.filter-input {
  height: 34px;
  padding: 0 12px;
  border: 1px solid var(--border, rgba(124, 92, 220, 0.16));
  border-radius: 6px;
  background: var(--bg-panel, #fff);
  font-size: 13px;
  color: var(--text-primary, #23202e);
  outline: none;
  min-width: 140px;
  font-family: inherit;
}

.type-tabs {
  display: flex;
  gap: 2px;
  padding: 3px;
  background: rgba(107, 63, 191, 0.04);
  border-radius: 9px;
  margin-bottom: 12px;
  overflow-x: auto;
}

.type-tab {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 5px 14px;
  border-radius: 7px;
  font-size: 11.5px;
  font-weight: 500;
  color: var(--text-secondary, #5a5a7a);
  background: none;
  border: 1px solid transparent;
  cursor: pointer;
  white-space: nowrap;
  font-family: inherit;
}

.type-tab.active {
  background: var(--bg-panel, #fff);
  color: var(--primary, #6c5ce7);
  font-weight: 600;
  border-color: var(--border-strong, #d5cfe3);
}

.type-tab__count {
  font-size: 10px;
  font-weight: 700;
  padding: 1px 6px;
  border-radius: 999px;
  background: var(--bg-subtle, #f0ecf8);
  color: var(--text-tertiary, #8a8699);
  font-variant-numeric: tabular-nums;
}

.type-tab.active .type-tab__count {
  background: var(--primary-soft, rgba(108, 92, 231, 0.08));
  color: var(--primary, #6c5ce7);
}

.cell-mono {
  font-variant-numeric: tabular-nums;
  color: var(--text-secondary, #5a5a7a);
  font-size: 11.5px;
}

.link-btn {
  border: 0;
  background: transparent;
  padding: 0;
  font-size: 12px;
  color: var(--primary, #6c5ce7);
  cursor: pointer;
  font-family: inherit;
}

.pager-wrap {
  display: flex;
  justify-content: flex-end;
  padding-top: 16px;
}

/* 详情弹窗 */
.detail-content {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.detail-subtitle {
  margin: 0;
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary, #23202e);
  padding-bottom: 8px;
  border-bottom: 1px solid var(--border, rgba(124, 92, 220, 0.08));
}

.info-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px 16px;
}

.info-item {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.info-item.full {
  grid-column: 1 / -1;
}

.info-item span {
  font-size: 11px;
  color: var(--text-tertiary, #8a8699);
}

.info-item b {
  font-size: 13px;
  font-weight: 500;
  color: var(--text-primary, #23202e);
  word-break: break-all;
}

.text-danger {
  color: #dc2626;
}

.data-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 12px;
}

.data-table th {
  text-align: left;
  padding: 8px 10px;
  font-size: 11px;
  font-weight: 600;
  color: var(--text-tertiary, #8a8699);
  background: var(--bg-subtle, rgba(124, 92, 220, 0.03));
  border-bottom: 1px solid var(--border, rgba(124, 92, 220, 0.12));
}

.data-table td {
  padding: 8px 10px;
  border-bottom: 1px solid var(--border, rgba(124, 92, 220, 0.06));
  color: var(--text-primary, #23202e);
}

.cell-old {
  color: #dc2626;
  font-variant-numeric: tabular-nums;
}

.cell-new {
  color: #16a34a;
  font-weight: 500;
  font-variant-numeric: tabular-nums;
}

.empty-hint {
  padding: 40px 20px;
  text-align: center;
  font-size: 13px;
  color: var(--text-tertiary, #8a8699);
}
</style>
