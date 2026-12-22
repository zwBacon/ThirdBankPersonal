<script setup lang="ts">
// [重写] P11 续作（PAGE_SPEC v1.0.2 P11 / API_CONTRACT v1.0.3 §3.15）
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useTable } from '@/composables/useTable'
import { useDict } from '@/composables/useDict'
import { useMessage } from '@/composables/useMessage'
import { useSubmit } from '@/composables/useSubmit'
import {
  renewConfigApi,
  renewRecordApi,
} from '@/modules/product-center/api/product-center'
import type {
  RenewConfig,
  RenewRecord,
  RenewExecuteReq,
  RenewConfigSaveReq,
} from '@/modules/product-center/types/renew'
import type { AppError } from '@/types/api'
import DataTable, { type Column } from '@/components/aurum/DataTable.vue'
import Pagination from '@/components/Pagination.vue'
import Modal from '@/components/Modal.vue'
import FormItem from '@/components/FormItem.vue'
import DictSelect from '@/components/DictSelect.vue'
import StatusTag, { type StatusTheme } from '@/components/aurum/StatusTag.vue'
import AmountInput from '@/components/AmountInput.vue'
import ProductPicker from '@/modules/product-center/components/ProductPicker.vue'
import Tabs from '@/components/Tabs.vue'
import Loading from '@/components/Loading.vue'
import { formatAmount, formatRate } from '@/utils/format'

const router = useRouter()
const { success: toastSuccess, warning: toastWarning, error: toastError } = useMessage()
const { submitting, withSubmit } = useSubmit()

const renewTypeDict = useDict('RENEW_TYPE')
const renewStatusDict = useDict('RENEW_STATUS')
const renewRateTypeDict = useDict('RENEW_RATE_TYPE')

/* ==================== Tab ==================== */
const activeTab = ref<'records' | 'config'>('records')
const tabs = [
  { key: 'records', label: '续作记录' },
  { key: 'config', label: '自动转存规则' },
]

/* ==================== Tab 1：续作记录 ==================== */
const { rows: recordRows, total: recordTotal, pageNum: recordPage, pageSize: recordPageSize,
  loading: recordLoading, error: recordError, query: recordQuery, load: recordLoad } =
  useTable<RenewRecord, { productId: string; renewStatus: string; renewType: string; renewDate: string }>({
    initialQuery: { productId: '', renewStatus: '', renewType: '', renewDate: '' },
    fetcher: (q) =>
      renewRecordApi.page({
        pageNum: q.pageNum,
        pageSize: q.pageSize,
        productId: q.productId || undefined,
        renewStatus: q.renewStatus || undefined,
        renewType: q.renewType || undefined,
        renewDate: q.renewDate || undefined,
      }),
  })

const recordColumns: Column[] = [
  { key: 'renewCode', title: '续作编码', width: 130 },
  { key: 'productName', title: '产品' },
  { key: 'customerName', title: '客户', width: 100 },
  { key: 'originalAmount', title: '原金额', width: 120, slot: true },
  { key: 'renewAmount', title: '续作金额', width: 120, slot: true },
  { key: 'renewRate', title: '利率', width: 80, slot: true },
  { key: 'renewType', title: '类型', width: 70, slot: true },
  { key: 'renewDate', title: '续作日期', width: 110 },
  { key: 'renewStatus', title: '状态', width: 90, slot: true },
  { key: 'actions', title: '操作', width: 90, slot: true },
]

function renewStatusTheme(status: string): StatusTheme {
  if (status === 'SUCCESS') return 'success'
  if (status === 'FAILED') return 'danger'
  return 'default'
}

/* ==================== Tab 2：自动转存规则 ==================== */
const selectedProductId = ref('')
const configLoading = ref(false)
const configError = ref<AppError | null>(null)
const configExists = ref(false)

const configForm = reactive<RenewConfig>({
  id: '',
  productId: '',
  autoRenewFlag: 'FALSE',
  renewTermValue: '',
  renewTermUnit: 'MONTH',
  renewRateType: 'CURRENT',
  renewCustomRate: '',
  notifyBeforeDays: '7',
  enabledFlag: 'TRUE',
})

async function loadConfig() {
  if (!selectedProductId.value) {
    configExists.value = false
    return
  }
  configLoading.value = true
  configError.value = null
  try {
    const res = await renewConfigApi.getByProduct(selectedProductId.value)
    const d = res.data
    configExists.value = true
    Object.assign(configForm, {
      id: d.id,
      productId: selectedProductId.value,
      autoRenewFlag: d.autoRenewFlag || 'FALSE',
      renewTermValue: d.renewTermValue || '',
      renewTermUnit: d.renewTermUnit || 'MONTH',
      renewRateType: d.renewRateType || 'CURRENT',
      renewCustomRate: d.renewCustomRate || '',
      notifyBeforeDays: d.notifyBeforeDays || '7',
      enabledFlag: d.enabledFlag || 'TRUE',
    })
  } catch {
    configExists.value = false
    Object.assign(configForm, {
      id: '',
      productId: selectedProductId.value,
      autoRenewFlag: 'FALSE',
      renewTermValue: '',
      renewTermUnit: 'MONTH',
      renewRateType: 'CURRENT',
      renewCustomRate: '',
      notifyBeforeDays: '7',
      enabledFlag: 'TRUE',
    })
  } finally {
    configLoading.value = false
  }
}

watch(selectedProductId, () => void loadConfig())

async function handleSaveConfig() {
  if (!selectedProductId.value) {
    toastWarning('请先选择产品')
    return
  }
  await withSubmit(async () => {
    const req: RenewConfigSaveReq = {
      productId: selectedProductId.value,
      autoRenewFlag: configForm.autoRenewFlag,
      renewTermValue: configForm.renewTermValue,
      renewTermUnit: configForm.renewTermUnit,
      renewRateType: configForm.renewRateType,
      renewCustomRate: configForm.renewCustomRate || undefined,
      notifyBeforeDays: configForm.notifyBeforeDays,
      enabledFlag: configForm.enabledFlag,
    }
    await renewConfigApi.save(req)
    toastSuccess('保存成功')
    await loadConfig()
  })
}

async function handleDeleteConfig() {
  if (!selectedProductId.value) return
  if (!window.confirm('确认删除该产品的自动转存规则？')) return
  await withSubmit(async () => {
    await renewConfigApi.removeByProduct(selectedProductId.value)
    toastSuccess('已删除')
    await loadConfig()
  })
}

/* ==================== 执行续作弹窗 ==================== */
const showExecuteModal = ref(false)
const executeForm = reactive<RenewExecuteReq>({
  holdingId: '',
  renewAmount: '',
  renewRate: '',
  renewType: 'MANUAL',
  renewDate: '',
})

function openExecute() {
  Object.assign(executeForm, {
    holdingId: '',
    renewAmount: '',
    renewRate: '',
    renewType: 'MANUAL',
    renewDate: '',
  })
  showExecuteModal.value = true
}

async function handleExecute() {
  if (!executeForm.holdingId || !executeForm.renewAmount) {
    toastWarning('请填写持有记录 ID 与续作金额')
    return
  }
  await withSubmit(async () => {
    const res = await renewRecordApi.execute(executeForm)
    toastSuccess(`续作成功，记录 ID：${res.data.id}`)
    showExecuteModal.value = false
    recordLoad()
  })
}

/* ==================== 取消续作 ==================== */
async function handleCancel(row: RenewRecord) {
  if (!window.confirm('确认取消该续作记录？')) return
  await withSubmit(async () => {
    await renewRecordApi.cancel(row.id)
    toastSuccess('已取消')
    recordLoad()
  })
}

/* ==================== 初始化 ==================== */
onMounted(() => {
  // useTable 自动 load
})
</script>

<template>
  <div class="au-page renew-view">
    <header class="au-page-header">
      <nav class="au-breadcrumb">
        <a class="au-breadcrumb-link" @click="router.push({ name: 'product-board' })">产品中心</a>
        <span class="au-breadcrumb-sep">›</span>
        <span class="au-breadcrumb-current">续作管理</span>
      </nav>
      <div class="au-actions">
        <button v-if="activeTab === 'records'" class="au-btn-primary" type="button" @click="openExecute">
          执行续作
        </button>
      </div>
    </header>

    <Tabs :model-value="activeTab" :tabs="tabs" @change="(v) => (activeTab = v as typeof activeTab)" />

    <!-- Tab 1：续作记录 -->
    <div v-if="activeTab === 'records'" class="tab-content">
      <form class="filter-bar" @submit.prevent="recordLoad">
        <DictSelect v-model="recordQuery.renewStatus" dict-code="RENEW_STATUS" placeholder="全部状态" clearable />
        <DictSelect v-model="recordQuery.renewType" dict-code="RENEW_TYPE" placeholder="全部类型" clearable />
        <input v-model="recordQuery.renewDate" class="filter-input" type="date" />
        <button class="au-btn-primary" type="submit">查询</button>
      </form>

      <DataTable :loading="recordLoading" :error="recordError" :columns="recordColumns" :data="recordRows"
        empty-text="暂无续作记录" @retry="recordLoad">
        <template #cell-originalAmount="{ row }">{{ formatAmount(row.originalAmount) }}</template>
        <template #cell-renewAmount="{ row }">{{ formatAmount(row.renewAmount) }}</template>
        <template #cell-renewRate="{ row }">{{ formatRate(row.renewRate) }}</template>
        <template #cell-renewType="{ row }">{{ renewTypeDict.labelOf(row.renewType) || row.renewType }}</template>
        <template #cell-renewStatus="{ row }">
          <StatusTag :theme="renewStatusTheme(row.renewStatus)">
            {{ renewStatusDict.labelOf(row.renewStatus) || row.renewStatus }}
          </StatusTag>
        </template>
        <template #cell-actions="{ row }">
          <button v-if="row.renewStatus === 'SUCCESS'" class="link-btn danger" type="button"
            @click="handleCancel(row)">取消</button>
        </template>
      </DataTable>
      <div class="pager-wrap">
        <Pagination v-model:page="recordPage" v-model:page-size="recordPageSize" :total="recordTotal"
          @change="recordLoad" />
      </div>
    </div>

    <!-- Tab 2：自动转存规则 -->
    <div v-else class="tab-content">
      <div class="config-toolbar">
        <span class="config-toolbar__label">选择产品：</span>
        <ProductPicker v-model="selectedProductId" placeholder="请选择产品" />
      </div>

      <Loading v-if="configLoading" text="加载规则…" />
      <div v-else-if="!selectedProductId" class="empty-hint">请先选择产品</div>
      <template v-else>
        <div class="config-form">
          <FormItem label="是否自动转存">
            <select v-model="configForm.autoRenewFlag" class="form-input">
              <option value="TRUE">是</option>
              <option value="FALSE">否</option>
            </select>
          </FormItem>
          <FormItem label="转存期限值">
            <input v-model="configForm.renewTermValue" class="form-input" placeholder="如 12" />
          </FormItem>
          <FormItem label="期限单位">
            <select v-model="configForm.renewTermUnit" class="form-input">
              <option value="DAY">天</option>
              <option value="WEEK">周</option>
              <option value="MONTH">月</option>
              <option value="YEAR">年</option>
            </select>
          </FormItem>
          <FormItem label="转存利率类型">
            <DictSelect v-model="configForm.renewRateType" dict-code="RENEW_RATE_TYPE" placeholder="请选择" />
          </FormItem>
          <FormItem v-if="configForm.renewRateType === 'CUSTOM'" label="自定义利率（%）">
            <input v-model="configForm.renewCustomRate" class="form-input" type="number" step="0.01" />
          </FormItem>
          <FormItem label="提前提醒天数">
            <input v-model="configForm.notifyBeforeDays" class="form-input" type="number" min="0" />
          </FormItem>
          <FormItem label="是否启用">
            <select v-model="configForm.enabledFlag" class="form-input">
              <option value="TRUE">启用</option>
              <option value="FALSE">禁用</option>
            </select>
          </FormItem>
        </div>
        <div class="config-actions">
          <button v-if="configExists" class="au-btn-ghost danger" type="button" @click="handleDeleteConfig">
            删除规则
          </button>
          <button class="au-btn-primary" type="button" :disabled="submitting" @click="handleSaveConfig">
            {{ submitting ? '保存中…' : '保存规则' }}
          </button>
        </div>
      </template>
    </div>

    <!-- 执行续作弹窗 -->
    <Modal v-model:open="showExecuteModal" title="执行续作" width="480px">
      <FormItem label="持有记录 ID" required>
        <input v-model="executeForm.holdingId" class="form-input" placeholder="如 holding-001" />
      </FormItem>
      <FormItem label="续作金额" required>
        <AmountInput v-model="executeForm.renewAmount" />
      </FormItem>
      <FormItem label="续作利率（%）">
        <input v-model="executeForm.renewRate" class="form-input" type="number" step="0.0001" />
      </FormItem>
      <FormItem label="续作类型">
        <DictSelect v-model="executeForm.renewType" dict-code="RENEW_TYPE" placeholder="请选择" />
      </FormItem>
      <FormItem label="续作日期">
        <input v-model="executeForm.renewDate" class="form-input" type="date" />
      </FormItem>
      <template #footer>
        <button class="au-btn-ghost" type="button" @click="showExecuteModal = false">取消</button>
        <button class="au-btn-primary" type="button" :disabled="submitting" @click="handleExecute">
          {{ submitting ? '提交中…' : '执行' }}
        </button>
      </template>
    </Modal>
  </div>
</template>

<style scoped>
.renew-view {
  padding: 32px 36px 40px;
  max-width: 1400px;
}



.tab-content {
  margin-top: 20px;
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
  font-family: inherit;
}

.config-toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 20px;
}

.config-toolbar__label {
  font-size: 13px;
  font-weight: 500;
  color: var(--text-secondary, #5a5a7a);
}

.config-form {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
  max-width: 720px;
  padding: 20px;
  background: var(--bg-panel, #fff);
  border: 1px solid var(--border, rgba(124, 92, 220, 0.12));
  border-radius: 8px;
}

.config-actions {
  display: flex;
  gap: 10px;
  margin-top: 16px;
  justify-content: flex-end;
}

.empty-hint {
  padding: 60px 20px;
  text-align: center;
  font-size: 13px;
  color: var(--text-tertiary, #8a8699);
  background: var(--bg-subtle, rgba(124, 92, 220, 0.03));
  border-radius: 8px;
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

.link-btn.danger {
  color: #dc2626;
}

.pager-wrap {
  display: flex;
  justify-content: flex-end;
  padding-top: 16px;
}

.form-input {
  width: 100%;
  height: 36px;
  padding: 0 12px;
  border: 1px solid var(--border, rgba(124, 92, 220, 0.16));
  border-radius: 6px;
  background: var(--bg-panel, #fff);
  color: var(--text-primary, #23202e);
  font-size: 13px;
  outline: none;
  box-sizing: border-box;
  font-family: inherit;
}
</style>
