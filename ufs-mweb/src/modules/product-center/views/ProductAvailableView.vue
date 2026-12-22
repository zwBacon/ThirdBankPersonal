<script setup lang="ts">
// 可售产品视图 / 货架（只读）
// 契约：GET /dashboard/shelf-view；期次 / 可售形态 / 额度 / 渠道发布状态待切 /v2 批量接口
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { useTable } from '@/composables/useTable'
import { useDict } from '@/composables/useDict'
import { dashboardApi } from '@/modules/product-center/api/product-center'
import type {
  AvailableProduct,
  AvailableProductQuery,
} from '@/modules/product-center/types/dashboard'
import DataTable, { type Column } from '@/components/aurum/DataTable.vue'
import Pagination from '@/components/Pagination.vue'
import DictSelect from '@/components/DictSelect.vue'
import StatusTag, { type StatusTheme } from '@/components/aurum/StatusTag.vue'
import { DICT_KEYS } from '@/utils/constants'

const router = useRouter()
const lifecycleDict = useDict(DICT_KEYS.LIFECYCLE_STAGE)
const issueStatusDict = useDict('ISSUE_LIFECYCLE_STATUS')
const saleModeDict = useDict('SALE_MODE')
const publishStatusDict = useDict('CHANNEL_PUBLISH_STATUS')

/**
 * 旧聚合接口未返回期次 / 额度 / 渠道发布状态字段；
 * 第三轮切 /v2 批量接口后由后端补齐，当前无值统一渲染 '—'。
 */
interface AvailableRow extends AvailableProduct {
  issueCode?: string
  issueName?: string
  issueLifecycleStatus?: string
  saleMode?: string | null
  saleLabel?: string | null
  quotaAvailable?: string
  publishStatus?: string
}

/** 表格需要稳定行键，货架行以 productId 作为 id */
type ShelfRow = AvailableRow & { id: string }

const { rows, total, pageNum, pageSize, loading, error, query, load, search, reset } =
  useTable<ShelfRow, AvailableProductQuery>({
    initialQuery: {
      catalogCode: '',
      customerSegment: '',
      channelCode: '',
      lifecycleStage: '',
    },
    fetcher: async (q) => {
      const res = await dashboardApi.shelfView(q)
      return {
        ...res,
        records: res.records.map((item) => ({ ...item, id: item.productId })),
      }
    },
  })

/** useTable 的 rows 为内部断言的 Ref 形状，这里转成表格可展开的数据 */
const tableRows = computed(() => rows.value)

const columns: Column[] = [
  { key: 'productCode', title: '产品编码', width: 130 },
  { key: 'productName', title: '产品名称' },
  { key: 'catalogName', title: '所属目录', width: 140, slot: true },
  { key: 'customerSegment', title: '客群', width: 120, slot: true },
  { key: 'riskLevel', title: '风险等级', width: 100, slot: true },
  { key: 'lifecycleStage', title: '生命周期阶段', width: 130, slot: true },
  // TODO(第三轮：改为 /v2 期次与额度批量接口)
  { key: 'issue', title: '期次', width: 170, slot: true },
  { key: 'issueLifecycleStatus', title: '期次状态', width: 110, slot: true },
  { key: 'saleLabel', title: '可售形态', width: 120, slot: true },
  { key: 'quotaAvailable', title: '额度可用', width: 120, slot: true },
  { key: 'channelName', title: '渠道', width: 140, slot: true },
  { key: 'publishStatus', title: '渠道发布状态', width: 130, slot: true },
]

function issueText(row: ShelfRow): string {
  return [row.issueCode, row.issueName].filter(Boolean).join(' · ') || '—'
}

/* ==================== 查询 / 重置 ==================== */
function onSearch() {
  search()
}

function onReset() {
  reset()
}
</script>

<template>
  <div class="au-page available-view">
    <header class="au-page-header">
      <nav class="au-breadcrumb">
        <a class="au-breadcrumb-link" @click="router.push({ name: 'product-board' })">产品中心</a>
        <span class="au-breadcrumb-sep">›</span>
        <span class="au-breadcrumb-current">可售产品视图</span>
        <span class="au-breadcrumb-meta">共 {{ total }} 个可售产品</span>
      </nav>
    </header>

    <p class="view-note">只读视图，不承担审批与配置。期次、可售形态、额度与渠道发布状态以 /v2 批量接口下发为准。</p>

    <form class="filter-bar" @submit.prevent="onSearch">
      <div class="filter-bar__field">
        <input v-model="query.catalogCode" class="filter-input" type="text" placeholder="产品目录编码"
          autocomplete="off" />
      </div>
      <div class="filter-bar__field">
        <DictSelect v-model="query.customerSegment" dict-code="CUSTOMER_LEVEL" placeholder="客群" clearable />
      </div>
      <div class="filter-bar__field">
        <DictSelect v-model="query.channelCode" dict-code="SALE_CHANNEL" placeholder="渠道" clearable />
      </div>
      <div class="filter-bar__field">
        <DictSelect v-model="query.lifecycleStage" :dict-code="DICT_KEYS.LIFECYCLE_STAGE" placeholder="生命周期阶段"
          clearable />
      </div>
      <div class="filter-bar__actions">
        <button class="au-btn-primary" type="submit">查询</button>
        <button class="au-btn-ghost" type="button" @click="onReset">重置</button>
      </div>
    </form>

    <div class="table-wrap">
      <DataTable :loading="loading" :error="error" :columns="columns" :data="tableRows" empty-text="暂无可售产品"
        @retry="load">
        <template #cell-catalogName="{ row }">
          <span class="cell-soft">{{ row.catalogName || '—' }}</span>
        </template>
        <template #cell-customerSegment="{ row }">
          <span class="cell-soft">{{ row.customerSegment || '—' }}</span>
        </template>
        <template #cell-riskLevel="{ row }">
          <span class="cell-soft">{{ row.riskLevel || '—' }}</span>
        </template>
        <template #cell-lifecycleStage="{ row }">
          <span class="cell-soft">{{ lifecycleDict.labelOf(row.lifecycleStage) || row.lifecycleStage || '—' }}</span>
        </template>
        <template #cell-issue="{ row }">
          <span class="cell-soft">{{ issueText(row) }}</span>
        </template>
        <template #cell-issueLifecycleStatus="{ row }">
          <StatusTag v-if="row.issueLifecycleStatus"
            :theme="issueStatusDict.themeOf(row.issueLifecycleStatus) as StatusTheme">
            {{ issueStatusDict.labelOf(row.issueLifecycleStatus) }}
          </StatusTag>
          <span v-else class="cell-soft">—</span>
        </template>
        <template #cell-saleLabel="{ row }">
          <StatusTag v-if="row.saleLabel" :theme="saleModeDict.themeOf(row.saleMode) as StatusTheme">
            {{ row.saleLabel }}
          </StatusTag>
          <span v-else class="cell-soft">—</span>
        </template>
        <template #cell-quotaAvailable="{ row }">
          <span class="cell-soft">{{ row.quotaAvailable ?? '—' }}</span>
        </template>
        <template #cell-channelName="{ row }">
          <span class="cell-soft">{{ row.channelName || row.channelCode || '—' }}</span>
        </template>
        <template #cell-publishStatus="{ row }">
          <StatusTag v-if="row.publishStatus" :theme="publishStatusDict.themeOf(row.publishStatus) as StatusTheme">
            {{ publishStatusDict.labelOf(row.publishStatus) }}
          </StatusTag>
          <span v-else class="cell-soft">—</span>
        </template>
      </DataTable>
    </div>

    <div class="pager-wrap">
      <Pagination v-model:page="pageNum" v-model:page-size="pageSize" :total="total" @change="load" />
    </div>
  </div>
</template>

<style scoped>
.available-view {
  padding: 32px 36px 40px;
  max-width: 1440px;
}

.view-note {
  margin: 0 0 14px;
  padding: 10px 14px;
  border-radius: 8px;
  background: var(--bg-subtle, rgba(124, 92, 220, 0.04));
  border: 1px solid var(--border, rgba(124, 92, 220, 0.12));
  font-size: 12.5px;
  color: var(--text-secondary, #5f5b70);
}

.filter-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
  padding-bottom: 16px;
  border-bottom: 1px solid var(--border, rgba(124, 92, 220, 0.12));
  margin-bottom: 12px;
}

.filter-bar__field {
  flex: 0 0 auto;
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
  min-width: 160px;
  font-family: inherit;
}

.filter-input::placeholder {
  color: var(--text-tertiary, #a5a1b3);
}

.filter-input:focus {
  border-color: var(--primary, #6c5ce7);
  box-shadow: 0 0 0 3px var(--primary-ring, rgba(108, 92, 231, 0.12));
}

.filter-bar__actions {
  display: flex;
  gap: 8px;
  margin-left: auto;
}

.table-wrap {
  margin-top: 4px;
}

.cell-soft {
  color: var(--text-secondary, #5f5b70);
}

.pager-wrap {
  display: flex;
  justify-content: flex-end;
  padding-top: 16px;
}
</style>
