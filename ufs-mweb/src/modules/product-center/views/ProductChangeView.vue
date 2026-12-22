<script setup lang="ts">
// [重写] P13 产品变更（PAGE_SPEC v1.0.2 P13 / API_CONTRACT v1.0.3 §3.18）
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useTable } from '@/composables/useTable'
import { useDict } from '@/composables/useDict'
import { useMessage } from '@/composables/useMessage'
import { changeApi, versionApi } from '@/modules/product-center/api/product-center'
import { v2Api } from '@/modules/product-center/api/v2'
import { useProductAction } from '@/modules/product-center/composables/useProductAction'
import type {
  ProductChange,
  ChangeDetail,
} from '@/modules/product-center/types/change'
import type { ProductVersion } from '@/modules/product-center/types/version'
import type { AllowedAction, ProductState } from '@/modules/product-center/types/v2'
import type { AppError } from '@/types/api'
import Loading from '@/components/Loading.vue'
import Pagination from '@/components/Pagination.vue'
import EmptyState from '@/components/EmptyState.vue'
import StatusTag, { type StatusTheme } from '@/components/aurum/StatusTag.vue'
import ProductPicker from '@/modules/product-center/components/ProductPicker.vue'
import GuardErrorAlert from '@/modules/product-center/components/GuardErrorAlert.vue'
import Tabs from '@/components/Tabs.vue'
import Modal from '@/components/Modal.vue'
import FormItem from '@/components/FormItem.vue'
import DictSelect from '@/components/DictSelect.vue'
import { formatDateTime } from '@/utils/format'
import { ROUTE_NAMES } from '@/utils/constants'

const router = useRouter()
const { error: toastError } = useMessage()
// 统一动作：幂等键、二次确认、reason 提示、P01100/P01004 均由 composable 处理
const { submitting, guardErrors, run, clearGuardErrors } = useProductAction()

const changeTypeDict = useDict('CHANGE_TYPE')
const changeStatusDict = useDict('CHANGE_STATUS')
const changeLevelDict = useDict('CHANGE_LEVEL')

/* ==================== Tab ==================== */
const activeTab = ref<'changes' | 'versions'>('changes')
const tabs = [
  { key: 'changes', label: '变更申请' },
  { key: 'versions', label: '版本历史' },
]

/* ==================== Tab 1：变更申请 ==================== */
const changes = ref<ProductChange[]>([])
const changeTotal = ref(0)
const changeLoading = ref(false)
const changeError = ref<AppError | null>(null)
const changeQuery = reactive({
  pageNum: 1,
  pageSize: 10,
  status: '',
  changeType: '',
})

const statusFilter = ref('')

async function loadChanges() {
  changeLoading.value = true
  changeError.value = null
  try {
    const res = await changeApi.page({
      pageNum: changeQuery.pageNum,
      pageSize: changeQuery.pageSize,
      status: statusFilter.value || undefined,
      changeType: changeQuery.changeType || undefined,
    })
    changes.value = res.records ?? []
    changeTotal.value = Number(res.total)
  } catch (e) {
    changeError.value = e as AppError
    changes.value = []
    changeTotal.value = 0
  } finally {
    changeLoading.value = false
  }
}

/* 状态计数 */
const statusCount = ref<Record<string, string>>({})
async function loadStatusCount() {
  try {
    const res = await changeApi.statusCount()
    statusCount.value = res.data.counts ?? {}
  } catch {
    statusCount.value = {}
  }
}

// 状态页签由字典驱动，文案与顺序来自 CHANGE_STATUS
const statusTabs = computed(() => [
  { key: '', label: '全部', count: String(changeTotal.value) },
  ...changeStatusDict.items.value.map((i) => ({
    key: i.value,
    label: i.label,
    count: statusCount.value[i.value] || '0',
  })),
])

function changeStatusTab(key: string) {
  statusFilter.value = key
  changeQuery.pageNum = 1
  void loadChanges()
}

function changeChangePage(p: number) {
  changeQuery.pageNum = p
  void loadChanges()
}

/* ==================== 详情弹窗 ==================== */
const showDetailModal = ref(false)
const detailData = ref<ChangeDetail | null>(null)
const detailLoading = ref(false)

async function openDetail(row: ProductChange) {
  detailLoading.value = true
  detailData.value = null
  showDetailModal.value = true
  try {
    const res = await changeApi.detail(row.id)
    detailData.value = res.data ?? null
  } catch (e) {
    toastError((e as Error).message || '加载详情失败')
    showDetailModal.value = false
  } finally {
    detailLoading.value = false
  }
}

/* ==================== 发起变更 ==================== */
const showCreateModal = ref(false)
const createForm = reactive({
  productId: '',
  changeType: 'RATE_CHANGE',
  changeLevel: 'NORMAL',
  changeField: '',
  oldValue: '',
  newValue: '',
  reason: '',
})

function openCreate() {
  Object.assign(createForm, {
    productId: '',
    changeType: 'RATE_CHANGE',
    changeLevel: 'NORMAL',
    changeField: '',
    oldValue: '',
    newValue: '',
    reason: '',
  })
  clearGuardErrors()
  showCreateModal.value = true
}

async function handleCreate() {
  if (!createForm.productId || !createForm.changeField || !createForm.reason) {
    toastError('请填写产品、变更字段与变更原因')
    return
  }
  // 发起变更走统一动作：先取该产品 state，动作只从 allowedActions 中取
  let st: ProductState | undefined
  try {
    const res = await v2Api.state(createForm.productId)
    st = res.data
  } catch (e) {
    toastError((e as Error).message || '获取产品状态失败，请重试')
    return
  }
  if (!st) {
    toastError('获取产品状态失败，请重试')
    return
  }
  const action = st.allowedActions?.find((x) => x.code === 'initiate-change')
  if (!action || action.enabled !== true) {
    // 不发请求：优先展示后端阻断原因，其次动作自身文案
    clearGuardErrors()
    if (st.blockingReasons?.length) {
      guardErrors.value = [...st.blockingReasons]
    } else {
      toastError(action?.message || '当前产品未下发「发起变更」动作')
    }
    return
  }
  const result = await run(createForm.productId, action, {
    expectedVersion: st.version,
    reason: createForm.reason,
    params: {
      baseVersionId: st.currentParamVersion?.versionId,
      changeScope: [createForm.changeField],
      reason: createForm.reason,
    },
  })
  if (!result.ok) return
  showCreateModal.value = false
  void loadChanges()
  void loadStatusCount()
}

/* ==================== Tab 2：版本历史 ==================== */
const selectedProductId = ref('')
const versions = ref<ProductVersion[]>([])
const versionsLoading = ref(false)

async function loadVersions() {
  if (!selectedProductId.value) {
    versions.value = []
    return
  }
  versionsLoading.value = true
  try {
    const res = await versionApi.listByProduct(selectedProductId.value)
    versions.value = res.data ?? []
  } catch {
    versions.value = []
  } finally {
    versionsLoading.value = false
  }
}

/* ==================== 状态主题（来自字典 item_extra.theme） ==================== */
function statusTheme(status: string): StatusTheme {
  return changeStatusDict.themeOf(status) as StatusTheme
}

function levelTheme(level: string): StatusTheme {
  return changeLevelDict.themeOf(level) as StatusTheme
}

/* ==================== 动作（仅来自后端 allowedActions） ==================== */
function changeActions(c: ProductChange): AllowedAction[] {
  const list = (c as unknown as { allowedActions?: AllowedAction[] }).allowedActions ?? []
  return list.filter((a) => a.enabled)
}

async function onChangeAction(c: ProductChange, a: AllowedAction) {
  // 行内动作：先取该产品最新 state，拿到乐观锁版本与同名动作对象
  clearGuardErrors()
  let st: ProductState | undefined
  try {
    const res = await v2Api.state(c.productId)
    st = res.data
  } catch (e) {
    toastError((e as Error).message || '获取产品状态失败，请重试')
    return
  }
  if (!st) {
    toastError('获取产品状态失败，请重试')
    return
  }
  const action = st.allowedActions?.find((x) => x.code === a.code)
  if (!action) {
    // 动作已不在 allowedActions 中：不发请求，展示后端阻断原因
    if (st.blockingReasons?.length) {
      guardErrors.value = [...st.blockingReasons]
    } else {
      toastError(`当前产品不可执行「${a.label}」`)
    }
    return
  }
  const res = await run(c.productId, action, { expectedVersion: st.version })
  if (!res.ok) return
  void loadChanges()
  void loadStatusCount()
}

/* ==================== 导航 ==================== */
function goProductDetail(row: ProductChange) {
  router.push({ name: ROUTE_NAMES.PRODUCT_DETAIL, params: { id: row.productId } })
}

/* ==================== 初始化 ==================== */
onMounted(() => {
  void loadChanges()
  void loadStatusCount()
})
</script>

<template>
  <div class="au-page change-view">
    <header class="au-page-header">
      <nav class="au-breadcrumb">
        <a class="au-breadcrumb-link" @click="router.push({ name: 'product-board' })">产品中心</a>
        <span class="au-breadcrumb-sep">›</span>
        <span class="au-breadcrumb-current">产品变更</span>
      </nav>
      <div class="au-actions">
        <button v-if="activeTab === 'changes'" class="au-btn-primary" type="button" @click="openCreate">
          发起变更
        </button>
      </div>
    </header>

    <p class="rule-note">
      变更基于<b>已发布版本</b>生成新版本（参数 / 文件 / 额度 / 渠道），需重新匹配文档模板并生成销售文件，
      变更审批通过后按规则重新上架；不覆盖原版本。
    </p>

    <Tabs :model-value="activeTab" :tabs="tabs" @change="(v) => (activeTab = v as typeof activeTab)" />

    <!-- Tab 1：变更申请 -->
    <div v-if="activeTab === 'changes'" class="tab-content">
      <!-- 状态 Tab -->
      <nav class="status-tabs">
        <button v-for="tab in statusTabs" :key="tab.key" class="status-tab"
          :class="{ active: statusFilter === tab.key }" type="button" @click="changeStatusTab(tab.key)">
          {{ tab.label }}<span class="status-tab__count">{{ tab.count }}</span>
        </button>
      </nav>

      <!-- 列表动作的前置条件未满足（P01100 / 本地预检） -->
      <GuardErrorAlert
        v-if="guardErrors.length"
        :errors="guardErrors"
        title="动作前置条件未满足"
        class="list-guard-alert"
      />

      <Loading v-if="changeLoading" text="加载变更列表…" />
      <EmptyState v-else-if="changeError" title="加载失败" :description="changeError.message" />
      <EmptyState v-else-if="changes.length === 0" title="暂无变更记录" />

      <div v-else class="change-list">
        <article v-for="c in changes" :key="c.id" class="change-card">
          <div class="change-head">
            <span class="change-code">{{ c.changeCode }}</span>
            <button class="change-product" type="button" @click="goProductDetail(c)">
              {{ c.productName }}
            </button>
            <StatusTag :theme="levelTheme(c.changeLevel)">
              {{ changeLevelDict.labelOf(c.changeLevel) || c.changeLevel }}
            </StatusTag>
            <StatusTag :theme="statusTheme(c.status)">
              {{ changeStatusDict.labelOf(c.status) || c.status }}
            </StatusTag>
            <div class="change-actions">
              <button class="link-btn" type="button" @click="openDetail(c)">详情</button>
              <template v-if="changeActions(c).length">
                <button v-for="a in changeActions(c)" :key="a.code" class="link-btn" type="button"
                  :title="a.message || a.reasonCode || ''" @click="onChangeAction(c, a)">
                  {{ a.label }}
                </button>
              </template>
              <!-- 无动作时占位，不再使用旧接口兜底 -->
              <span v-else class="action-empty">—</span>
            </div>
          </div>

          <div class="change-type-row">
            <span class="change-type-label">类型</span>
            <span class="change-type-value">
              {{ changeTypeDict.labelOf(c.changeType) || c.changeType }}
            </span>
          </div>

          <div class="change-diff">
            <span class="diff-field">{{ c.changeField }}</span>
            <span class="diff-old">{{ c.oldValue || '—' }}</span>
            <span class="diff-arrow">→</span>
            <span class="diff-new">{{ c.newValue || '—' }}</span>
          </div>

          <div class="change-foot">
            <div class="foot-reason">
              <span class="foot-label">原因</span>
              <span class="foot-value">{{ c.reason }}</span>
            </div>
            <span class="foot-time">{{ formatDateTime(c.createdAt) }}</span>
          </div>
        </article>
      </div>

      <div v-if="changeTotal > 0" class="pager-wrap">
        <Pagination :page="changeQuery.pageNum" :page-size="changeQuery.pageSize" :total="changeTotal"
          @change="changeChangePage" />
      </div>
    </div>

    <!-- Tab 2：版本历史 -->
    <div v-else class="tab-content">
      <div class="version-toolbar">
        <span class="toolbar-label">选择产品：</span>
        <ProductPicker v-model="selectedProductId" placeholder="请选择产品" @change="loadVersions" />
      </div>

      <Loading v-if="versionsLoading" text="加载版本历史…" />
      <EmptyState v-else-if="!selectedProductId" title="请先选择产品" />
      <EmptyState v-else-if="versions.length === 0" title="暂无版本记录" />
      <table v-else class="data-table">
        <thead>
          <tr>
            <th style="width: 100px">版本</th>
            <th>描述</th>
            <th style="width: 140px">关联变更</th>
            <th style="width: 100px">创建人</th>
            <th style="width: 170px">创建时间</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="v in versions" :key="v.id">
            <td>
              <span class="version-tag">{{ v.versionNo }}</span>
            </td>
            <td>{{ v.versionDesc || '-' }}</td>
            <td class="cell-mono">{{ v.changeId || '-' }}</td>
            <td>{{ v.createdBy }}</td>
            <td class="cell-mono">{{ formatDateTime(v.createdAt) }}</td>
          </tr>
        </tbody>
      </table>
    </div>

    <!-- 详情弹窗 -->
    <Modal v-model:open="showDetailModal" title="变更详情" width="640px">
      <Loading v-if="detailLoading" />
      <div v-else-if="detailData" class="detail-content">
        <h3 class="detail-subtitle">字段变更</h3>
        <table class="data-table">
          <thead>
            <tr>
              <th>字段</th>
              <th>原值</th>
              <th>新值</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in detailData.items" :key="item.id">
              <td>{{ item.fieldLabel }}</td>
              <td class="cell-mono">{{ item.oldValue || '—' }}</td>
              <td class="cell-mono">{{ item.newValue || '—' }}</td>
            </tr>
          </tbody>
        </table>
        <template v-if="detailData.impact">
          <h3 class="detail-subtitle">影响评估</h3>
          <div class="impact-grid">
            <div class="impact-item">
              <span>受影响客户</span>
              <b>{{ detailData.impact.affectedCustomers }}</b>
            </div>
            <div class="impact-item">
              <span>受影响金额</span>
              <b>{{ detailData.impact.affectedAmount }}</b>
            </div>
            <div class="impact-item full">
              <span>影响说明</span>
              <b>{{ detailData.impact.impactDesc }}</b>
            </div>
          </div>
        </template>
      </div>
    </Modal>

    <!-- 发起变更弹窗 -->
    <Modal v-model:open="showCreateModal" title="发起产品变更" width="600px">
      <div class="form-grid">
        <FormItem label="产品" required>
          <ProductPicker v-model="createForm.productId" placeholder="请选择产品" />
        </FormItem>
        <FormItem label="变更类型" required>
          <DictSelect v-model="createForm.changeType" dict-code="CHANGE_TYPE" placeholder="请选择" />
        </FormItem>
        <FormItem label="变更级别">
          <DictSelect v-model="createForm.changeLevel" dict-code="CHANGE_LEVEL" placeholder="请选择" />
        </FormItem>
        <FormItem label="变更字段" required>
          <input v-model="createForm.changeField" class="form-input" placeholder="如 baseRate" />
        </FormItem>
        <FormItem label="原值">
          <input v-model="createForm.oldValue" class="form-input" />
        </FormItem>
        <FormItem label="新值">
          <input v-model="createForm.newValue" class="form-input" />
        </FormItem>
        <FormItem label="变更原因" class="full" required>
          <textarea v-model="createForm.reason" class="form-input" rows="3" placeholder="如：市场利率下行，需调整执行利率"></textarea>
        </FormItem>
      </div>
      <!-- 动作前置条件未满足（P01100 / state.blockingReasons） -->
      <GuardErrorAlert
        v-if="guardErrors.length"
        :errors="guardErrors"
        title="动作前置条件未满足"
        class="create-guard-alert"
      />
      <template #footer>
        <button class="au-btn-ghost" type="button" @click="showCreateModal = false">取消</button>
        <button class="au-btn-primary" type="button" :disabled="submitting" @click="handleCreate">
          {{ submitting ? '提交中…' : '创建变更' }}
        </button>
      </template>
    </Modal>
  </div>
</template>

<style scoped>
.change-view {
  padding: 32px 36px 40px;
  max-width: 1400px;
}

.rule-note {
  margin: 0 0 14px;
  padding: 9px 14px;
  font-size: 11.5px;
  line-height: 1.6;
  color: var(--text-secondary, #5a5a7a);
  background: var(--primary-soft, rgba(108, 92, 231, 0.05));
  border-left: 3px solid var(--primary, #6c5ce7);
  border-radius: 4px;
}

.rule-note b {
  color: var(--text-primary, #23202e);
}

.page-title {
  margin: 0;
  font-size: 22px;
  font-weight: 600;
  color: var(--text-primary, #23202e);
}

.page-sub {
  margin: 6px 0 0;
  font-size: 12.5px;
  color: var(--text-tertiary, #8a8699);
}

.tab-content {
  margin-top: 20px;
}

.status-tabs {
  display: flex;
  gap: 2px;
  padding: 3px;
  background: rgba(107, 63, 191, 0.04);
  border-radius: 9px;
  margin-bottom: 16px;
  overflow-x: auto;
}

.status-tab {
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

.status-tab.active {
  background: var(--bg-panel, #fff);
  color: var(--primary, #6c5ce7);
  font-weight: 600;
  border-color: var(--border-strong, #d5cfe3);
}

.status-tab__count {
  font-size: 10px;
  font-weight: 700;
  padding: 1px 6px;
  border-radius: 999px;
  background: var(--bg-subtle, #f0ecf8);
  color: var(--text-tertiary, #8a8699);
  font-variant-numeric: tabular-nums;
}

.status-tab.active .status-tab__count {
  background: var(--primary-soft, rgba(108, 92, 231, 0.08));
  color: var(--primary, #6c5ce7);
}

.change-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.change-card {
  padding: 16px 20px;
  background: var(--bg-panel, #fff);
  border: 1px solid var(--border, rgba(124, 92, 220, 0.12));
  border-radius: 8px;
  transition: border-color 0.15s;
}

.change-card:hover {
  border-color: var(--border-strong, #d5cfe3);
}

.change-head {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 12px;
}

.change-code {
  font-size: 11px;
  color: var(--text-tertiary, #8a8699);
  font-variant-numeric: tabular-nums;
}

.change-product {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary, #23202e);
  background: none;
  border: none;
  cursor: pointer;
  padding: 0;
  font-family: inherit;
}

.change-product:hover {
  color: var(--primary, #6c5ce7);
}

.change-actions {
  margin-left: auto;
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.action-empty {
  font-size: 12px;
  color: var(--text-tertiary, #8a8699);
}

.list-guard-alert {
  margin-bottom: 12px;
}

.change-type-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
  font-size: 11.5px;
}

.change-type-label {
  color: var(--text-tertiary, #8a8699);
}

.change-type-value {
  font-weight: 500;
  color: var(--text-primary, #23202e);
}

.change-diff {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 14px;
  background: var(--bg-subtle, rgba(124, 92, 220, 0.03));
  border-radius: 6px;
  margin-bottom: 10px;
  flex-wrap: wrap;
}

.diff-field {
  font-size: 11.5px;
  font-weight: 600;
  color: var(--text-secondary, #5a5a7a);
  min-width: 90px;
}

.diff-old {
  font-size: 12.5px;
  color: #dc2626;
  text-decoration: line-through;
  font-variant-numeric: tabular-nums;
}

.diff-arrow {
  color: var(--text-tertiary, #8a8699);
}

.diff-new {
  font-size: 12.5px;
  color: #16a34a;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.change-foot {
  display: flex;
  align-items: center;
  gap: 16px;
  font-size: 11.5px;
  flex-wrap: wrap;
}

.foot-label {
  color: var(--text-tertiary, #8a8699);
  margin-right: 6px;
}

.foot-value {
  color: var(--text-secondary, #5a5a7a);
}

.foot-time {
  margin-left: auto;
  color: var(--text-tertiary, #8a8699);
  font-variant-numeric: tabular-nums;
}

.version-toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 16px;
}

.toolbar-label {
  font-size: 13px;
  font-weight: 500;
  color: var(--text-secondary, #5a5a7a);
}

.data-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 12px;
  background: var(--bg-panel, #fff);
  border: 1px solid var(--border, rgba(124, 92, 220, 0.12));
  border-radius: 8px;
  overflow: hidden;
}

.data-table th {
  text-align: left;
  padding: 10px 12px;
  font-size: 11px;
  font-weight: 600;
  color: var(--text-tertiary, #8a8699);
  background: var(--bg-subtle, rgba(124, 92, 220, 0.03));
  border-bottom: 1px solid var(--border, rgba(124, 92, 220, 0.12));
}

.data-table td {
  padding: 10px 12px;
  border-bottom: 1px solid var(--border, rgba(124, 92, 220, 0.06));
  color: var(--text-primary, #23202e);
}

.cell-mono {
  font-variant-numeric: tabular-nums;
  color: var(--text-secondary, #5a5a7a);
}

.version-tag {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 10.5px;
  font-weight: 700;
  color: var(--primary, #6c5ce7);
  background: rgba(108, 92, 231, 0.1);
  font-variant-numeric: tabular-nums;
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

.impact-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.impact-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.impact-item.full {
  grid-column: 1 / -1;
}

.impact-item span {
  font-size: 11px;
  color: var(--text-tertiary, #8a8699);
}

.impact-item b {
  font-size: 13px;
  font-weight: 500;
  color: var(--text-primary, #23202e);
}

.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.form-grid .full {
  grid-column: 1 / -1;
}

.create-guard-alert {
  margin-top: 12px;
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

textarea.form-input {
  height: auto;
  padding: 8px 12px;
  resize: vertical;
  line-height: 1.5;
}
</style>
