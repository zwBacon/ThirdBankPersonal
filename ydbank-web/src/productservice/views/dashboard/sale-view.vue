<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { saleApi, type SaleProductVO } from '@/productservice/api/sale'
import { typeApi, type ProdTypeVO } from '@/productservice/api/type'
import StandardListPage from '@/common/templates/StandardListPage.vue'
import { YdDialog, YdSelect, YdTag, type SelectOption, type SelectValue } from '@/common/components'

/**
 * 可售产品视图（《产品中心》11.9）。
 * 只读：不提供任何写操作；列表数据范围与渠道、机构过滤由后端拦截，前端仅展示返回结果。
 */
const query = reactive({
  prodName: '',
  prodCode: '',
  prodTypeId: null as SelectValue | null,
  channelCode: '',
  orgCode: '',
  pageNum: 1,
  pageSize: 10,
})

const loading = ref(false)
const rows = ref<SaleProductVO[]>([])
const total = ref(0)
const prodTypes = ref<ProdTypeVO[]>([])

const prodTypeOptions = computed<SelectOption[]>(() =>
  prodTypes.value.map((item) => ({ label: `${item.prodTypeName}（${item.prodTypeCode}）`, value: item.id })),
)

function listText(codes: string[]): string {
  return codes.length === 0 ? '—' : codes.join('、')
}

function termText(row: SaleProductVO): string {
  if (row.termValue === null) return '—'
  return `${row.termValue} ${row.termUnit ?? ''}`
}

async function load() {
  loading.value = true
  try {
    const page = await saleApi.page({
      prodName: query.prodName || undefined,
      prodCode: query.prodCode || undefined,
      prodTypeId: query.prodTypeId === null ? undefined : Number(query.prodTypeId),
      channelCode: query.channelCode || undefined,
      orgCode: query.orgCode || undefined,
      pageNum: query.pageNum,
      pageSize: query.pageSize,
    })
    rows.value = page.records
    total.value = page.total
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  query.pageNum = 1
  load()
}

function handleReset() {
  query.prodName = ''
  query.prodCode = ''
  query.prodTypeId = null
  query.channelCode = ''
  query.orgCode = ''
  query.pageNum = 1
  load()
}

function handlePageChange(pageNum: number, pageSize: number) {
  query.pageNum = pageNum
  query.pageSize = pageSize
  load()
}

/* ==================== 只读详情 ==================== */
const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref<SaleProductVO | null>(null)

async function openDetail(row: SaleProductVO) {
  detail.value = null
  detailVisible.value = true
  detailLoading.value = true
  try {
    detail.value = await saleApi.detail(row.id)
  } finally {
    detailLoading.value = false
  }
}

onMounted(async () => {
  const typePage = await typeApi.page({ pageNum: 1, pageSize: 200 })
  prodTypes.value = typePage.records
  await load()
})
</script>

<template>
  <div class="yd-sale">
    <p class="yd-card yd-sale__notice">
      <YdTag text="只读" type="info" />
      <span>只读视图，不提供写操作；数据范围按渠道与机构由后端过滤，仅供查阅。</span>
    </p>

    <StandardListPage
      title="可售产品视图"
      :total="total"
      :page-num="query.pageNum"
      :page-size="query.pageSize"
      :loading="loading"
      @search="handleSearch"
      @reset="handleReset"
      @page-change="handlePageChange"
    >
      <template #query>
        <label class="yd-field">
          <span class="yd-field__label">产品名称</span>
          <input v-model="query.prodName" class="yd-control" placeholder="模糊匹配" />
        </label>
        <label class="yd-field">
          <span class="yd-field__label">产品代码</span>
          <input v-model="query.prodCode" class="yd-control" placeholder="模糊匹配" />
        </label>
        <label class="yd-field">
          <span class="yd-field__label">产品类型</span>
          <YdSelect v-model="query.prodTypeId" :options="prodTypeOptions" clearable placeholder="全部" />
        </label>
        <label class="yd-field">
          <span class="yd-field__label">渠道编码</span>
          <input v-model="query.channelCode" class="yd-control" placeholder="渠道编码" />
        </label>
        <label class="yd-field">
          <span class="yd-field__label">机构编码</span>
          <input v-model="query.orgCode" class="yd-control" placeholder="机构编码" />
        </label>
      </template>

      <template #table>
        <table class="yd-table">
          <thead>
            <tr>
              <th>产品代码</th>
              <th>产品名称</th>
              <th>产品类型</th>
              <th>币种</th>
              <th>起存金额</th>
              <th>执行利率</th>
              <th>存期</th>
              <th>发行起止</th>
              <th>起息日</th>
              <th>到期日</th>
              <th>已发布渠道</th>
              <th>可售机构</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="row in rows" :key="row.id">
              <td>{{ row.prodCode }}</td>
              <td>{{ row.prodName }}</td>
              <td>{{ row.prodTypeName }}</td>
              <td>{{ row.currency }}</td>
              <td>{{ row.minAmount ?? '—' }}</td>
              <td>{{ row.execRate ?? '—' }}</td>
              <td>{{ termText(row) }}</td>
              <td>{{ row.saleStartDate ?? '—' }} 至 {{ row.saleEndDate ?? '—' }}</td>
              <td>{{ row.valueDate ?? '—' }}</td>
              <td>{{ row.maturityDate ?? '—' }}</td>
              <td>{{ listText(row.channelCodes) }}</td>
              <td>{{ listText(row.orgCodes) }}</td>
              <td class="yd-sale__row-actions">
                <button
                  v-permission="'PRODUCT_SALE_LIST'"
                  type="button"
                  class="yd-btn yd-btn--text yd-btn--sm"
                  @click="openDetail(row)"
                >
                  详情
                </button>
              </td>
            </tr>
            <tr v-if="rows.length === 0">
              <td colspan="13" class="yd-sale__empty">暂无数据</td>
            </tr>
          </tbody>
        </table>
      </template>
    </StandardListPage>

    <YdDialog v-model:visible="detailVisible" title="可售产品详情" :width="880" :show-footer="false">
      <div v-if="detailLoading" class="yd-sale__empty">加载中…</div>
      <div v-else-if="detail" class="yd-sale__detail">
        <div class="yd-sale__detail-head">
          <h4 class="yd-sale__detail-title">{{ detail.prodName }}（{{ detail.prodCode }}）</h4>
          <YdTag text="只读" type="info" />
        </div>
        <div class="yd-sale__grid">
          <p><span>产品 ID</span>{{ detail.id }}</p>
          <p><span>产品代码</span>{{ detail.prodCode }}</p>
          <p><span>产品名称</span>{{ detail.prodName }}</p>
          <p><span>产品类型编码</span>{{ detail.prodTypeCode }}</p>
          <p><span>产品类型名称</span>{{ detail.prodTypeName }}</p>
          <p><span>币种</span>{{ detail.currency }}</p>
          <p><span>起存金额</span>{{ detail.minAmount ?? '—' }}</p>
          <p><span>执行利率</span>{{ detail.execRate ?? '—' }}</p>
          <p><span>存期</span>{{ termText(detail) }}</p>
          <p><span>发行开始日</span>{{ detail.saleStartDate ?? '—' }}</p>
          <p><span>发行结束日</span>{{ detail.saleEndDate ?? '—' }}</p>
          <p><span>起息日</span>{{ detail.valueDate ?? '—' }}</p>
          <p><span>到期日</span>{{ detail.maturityDate ?? '—' }}</p>
          <p><span>已发布渠道</span>{{ listText(detail.channelCodes) }}</p>
          <p><span>可售机构</span>{{ listText(detail.orgCodes) }}</p>
        </div>
        <p class="yd-sale__hint">本视图只读，不提供写操作。</p>
      </div>
    </YdDialog>
  </div>
</template>

<style scoped>
.yd-sale {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.yd-sale__notice {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 16px;
  color: var(--yd-text-secondary);
  font-size: 12px;
}

.yd-sale__row-actions {
  white-space: nowrap;
}

.yd-sale__empty {
  padding: 24px 0;
  color: var(--yd-text-tertiary);
  font-size: 12px;
  text-align: center;
}

.yd-sale__detail {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.yd-sale__detail-head {
  display: flex;
  align-items: center;
  gap: 8px;
}

.yd-sale__detail-title {
  font-size: 13px;
  font-weight: 600;
}

.yd-sale__grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
  gap: 8px 16px;
  font-size: 12px;
}

.yd-sale__grid > p {
  display: flex;
  gap: 8px;
}

.yd-sale__grid > p > span:first-child {
  min-width: 90px;
  color: var(--yd-text-tertiary);
}

.yd-sale__hint {
  color: var(--yd-text-tertiary);
  font-size: 12px;
}
</style>
