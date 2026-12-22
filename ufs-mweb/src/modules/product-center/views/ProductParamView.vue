<script setup lang="ts">
// [v2.6] 产品信息补充页（M1~M7）+ 克隆
// 数据源：productApi.fullDetail + GET /products/{id}/info
// 保存：PUT /products/{id}/info（字段白名单由后端 Schema 决定）
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useMessage } from '@/composables/useMessage'
import { useSubmit } from '@/composables/useSubmit'
import { useDict } from '@/composables/useDict'
import { useFieldRules } from '@/composables/useFieldRules'
import { productApi, paramApi } from '@/modules/product-center/api/product-center'
import { v2Api } from '@/modules/product-center/api/v2'
import { useProductState } from '@/modules/product-center/composables/useProductState'
import { useProductAction } from '@/modules/product-center/composables/useProductAction'
import type { ParamVersion } from '@/modules/product-center/types/param'
import type { ProductFullDetail } from '@/modules/product-center/types/product'
import type { Product } from '@/modules/product-center/types/product'
import type {
  Condition,
  ConditionGroup,
  FeatureConfig,
  ProductFieldConfig,
} from '@/modules/product-center/types/feature-config'
import type { FullFieldMeta, FullFieldSource } from '@/modules/product-center/types/feature-full'
import ProductPicker from '@/modules/product-center/components/ProductPicker.vue'
import ProductStateCell from '@/modules/product-center/components/ProductStateCell.vue'
import GuardErrorAlert from '@/modules/product-center/components/GuardErrorAlert.vue'
import AttachmentItemTable from '@/modules/product-center/components/AttachmentItemTable.vue'
import TextInput from '@/components/form/TextInput.vue'
import TextareaInput from '@/components/form/TextareaInput.vue'
import AmountInput from '@/components/AmountInput.vue'
import RateInput from '@/components/form/RateInput.vue'
import PercentInput from '@/components/form/PercentInput.vue'
import IntegerInput from '@/components/form/IntegerInput.vue'
import DatePicker from '@/components/DatePicker.vue'
import DictSelect from '@/components/DictSelect.vue'
import MultiSelect from '@/components/form/MultiSelect.vue'
import SwitchInput from '@/components/form/SwitchInput.vue'
import Modal from '@/components/Modal.vue'
import FormItem from '@/components/FormItem.vue'
import Loading from '@/components/Loading.vue'
import ErrorState from '@/components/ErrorState.vue'
import EmptyState from '@/components/EmptyState.vue'
import StatusTag from '@/components/aurum/StatusTag.vue'
import { ROUTE_NAMES } from '@/utils/constants'
import type { AppError } from '@/types/api'
import type { AllowedAction, QuotaSummary, SaleFileItem } from '@/modules/product-center/types/v2'

const router = useRouter()
const { success: toastSuccess, warning: toastWarning, error: toastError } = useMessage()
const { submitting, withSubmit } = useSubmit()

/* ==================== 状态 ==================== */
const selectedProductId = ref('')
const productDetail = ref<ProductFullDetail | null>(null)
const loading = ref(false)
const error = ref<AppError | null>(null)

/** 表单值扁平字典 */
const formValues = reactive<Record<string, unknown>>({})

interface ParamGroupMeta {
  key: string
  label: string
  description?: string
  fields: FullFieldMeta[]
}

/** 字段搜索 */
const searchText = ref('')

/* ==================== 克隆弹窗 ==================== */
const showCloneModal = ref(false)
const cloneSourceId = ref('')
const cloneOverwrite = ref(false)

/* ==================== 产品状态（接口驱动，只读） ==================== */
const { state, loading: stateLoading, reload: reloadState } = useProductState(selectedProductId)
/** 统一动作：入口只来自 allowedActions，本页不判断阶段 */
const { guardErrors, run } = useProductAction()

const versionStatusDict = useDict('PARAM_VERSION_STATUS')
const productTypeDict = useDict('PRODUCT_TYPE')
const businessLineDict = useDict('BUSINESS_LINE')
const issueStatusDict = useDict('ISSUE_LIFECYCLE_STATUS')

const currentParamVersion = computed(() => state.value?.currentParamVersion ?? null)
const currentVersionId = computed(() => currentParamVersion.value?.versionId ?? '')
const currentParamVersionId = computed(() => currentVersionId.value || undefined)

/** 当前版本高亮：按 versionId / no 匹配，不按状态字符串判断 */
function isCurrentVersion(version: ParamVersion): boolean {
  const cur = currentParamVersion.value
  if (!cur) return false
  return version.id === cur.versionId || version.versionNo === String(cur.no)
}

/* ==================== 参数版本快照（v2.0.0） ==================== */
const versions = ref<ParamVersion[]>([])
const versionsLoading = ref(false)

async function loadVersions() {
  if (!selectedProductId.value) {
    versions.value = []
    return
  }
  versionsLoading.value = true
  try {
    const res = await paramApi.versions(selectedProductId.value)
    versions.value = res.data ?? []
  } catch {
    versions.value = []
  } finally {
    versionsLoading.value = false
  }
}

async function handleRollback(version: ParamVersion) {
  // 回滚走统一动作 rollback-param，动作与可用性只来自 allowedActions
  const action = state.value?.allowedActions?.find((a) => a.code === 'rollback-param')
  if (!action) {
    toastWarning('当前状态未下发「参数回滚」动作')
    return
  }
  if (!window.confirm(`确认基于版本「${version.versionLabel || version.versionNo}」生成新的参数版本？`)) return
  const result = await run(selectedProductId.value, action, {
    expectedVersion: state.value?.version,
    params: { targetVersionId: version.id },
  })
  if (!result.ok) return
  await reloadState()
  await loadProduct()
  await loadVersions()
}

/* ==================== 加载产品 ==================== */
async function loadProduct() {
  if (!selectedProductId.value) {
    productDetail.value = null
    fieldConfig.value = null
    configError.value = null
    versions.value = []
    quota.value = null
    return
  }
  loading.value = true
  error.value = null
  try {
    const [detailRes, infoRes] = await Promise.all([
      productApi.fullDetail(selectedProductId.value),
      productApi.getInfo(selectedProductId.value),
    ])
    productDetail.value = detailRes.data ?? null
    hydrateForm(infoRes.data ?? {})
    await loadFieldConfig(detailRes.data?.basic.productType ?? '')
    void loadVersions()
    void loadQuota()
  } catch (e) {
    error.value = e as AppError
    productDetail.value = null
  } finally {
    loading.value = false
  }
}

/** 把信息补充内容展开到 formValues（含新建页只读上下文） */
function hydrateForm(data: Record<string, unknown>) {
  Object.keys(formValues).forEach((k) => delete formValues[k])
  for (const [k, v] of Object.entries(data)) {
    if (['productId', 'createdBy', 'createdAt', 'updatedBy', 'updatedAt', 'deletedFlag', 'version'].includes(k)) {
      continue
    }
    formValues[k] = v ?? ''
  }
}

watch(selectedProductId, () => void loadProduct())

/* ==================== 当前币种 ==================== */
const currencyCode = computed(() => productDetail.value?.basic.currencyCode ?? 'CNY')

/** 当前产品类型对应的字段配置（后端 feature-config） */
const fieldConfig = ref<FeatureConfig | null>(null)
const configLoading = ref(false)
const configError = ref<AppError | null>(null)

/** 可见分组（后端按产品类型下发，前端只渲染） */
const visibleGroups = computed<ParamGroupMeta[]>(() => {
  if (!fieldConfig.value) return []
  const groupMap = new Map<string, ParamGroupMeta>()
  const seen = new Set<string>()
  for (const set of fieldConfig.value.featureSets ?? []) {
    for (const field of set.fields ?? []) {
      if (seen.has(field.key)) continue
      if (!isFieldVisible(field)) continue
      seen.add(field.key)
      const groupKey = field.fieldGroup || set.setCode
      const groupLabel = field.fieldGroup || set.setName || set.setCode
      let group = groupMap.get(groupKey)
      if (!group) {
        group = { key: groupKey, label: groupLabel, fields: [] }
        groupMap.set(groupKey, group)
      }
      group.fields.push(toFieldMeta(field, set.setCode))
    }
  }
  const groups = Array.from(groupMap.values())
  const q = searchText.value.trim().toLowerCase()
  if (!q) return groups
  return groups
    .map((g) => ({
      ...g,
      fields: g.fields.filter(
        (f) =>
          f.label.toLowerCase().includes(q) ||
          f.key.toLowerCase().includes(q) ||
          g.label.toLowerCase().includes(q),
      ),
    }))
    .filter((g) => g.fields.length > 0)
})

function toFieldMeta(field: ProductFieldConfig, source: string): FullFieldMeta {
  return {
    key: field.key,
    label: field.label,
    type: field.type,
    dictCode: field.dictCode,
    required: field.required || (field.requiredWhen ? evalGroup(field.requiredWhen) : false),
    placeholder: field.placeholder,
    help: field.help,
    maxLength: field.rules?.find((r) => typeof r.maxLength === 'number')?.maxLength,
    precision: field.precision,
    source: source as FullFieldSource,
  }
}

/* ==================== 显隐条件 ==================== */
function isFieldVisible(field: ProductFieldConfig): boolean {
  return evalGroup(field.visibleWhen)
}

function evalGroup(group?: ConditionGroup | null): boolean {
  if (!group || !group.conditions || group.conditions.length === 0) return true
  const results = group.conditions.map((c) => ('conditions' in c ? evalGroup(c) : evalCondition(c)))
  return group.logic === 'OR' ? results.some(Boolean) : results.every(Boolean)
}

function evalCondition(c: Condition): boolean {
  const raw = formValues[c.field]
  const values = Array.isArray(raw) ? raw.map(String) : String(raw ?? '').split(',').filter(Boolean)
  const value = raw == null ? '' : String(raw)
  switch (c.op) {
    case 'eq':
      return value !== '' && value === String(c.value ?? '')
    case 'ne':
      return value !== String(c.value ?? '')
    case 'in':
      return Array.isArray(c.value) ? values.some((v) => (c.value as unknown[]).map(String).includes(v)) : false
    case 'notIn':
      return Array.isArray(c.value) ? !values.some((v) => (c.value as unknown[]).map(String).includes(v)) : true
    case 'truthy':
      return value !== '' && value !== 'false' && value !== 'FALSE'
    case 'falsy':
      return value === '' || value === 'false' || value === 'FALSE'
    case 'contains':
      return values.includes(String(c.value ?? ''))
    case 'gt':
      return Number(value) > Number(c.value)
    case 'lt':
      return Number(value) < Number(c.value)
    default:
      return true
  }
}

async function loadFieldConfig(type: string) {
  if (!type) {
    fieldConfig.value = null
    return
  }
  configLoading.value = true
  configError.value = null
  try {
    const res = await productApi.featureConfig(type)
    fieldConfig.value = res.data ?? null
  } catch (e) {
    fieldConfig.value = null
    configError.value = e as AppError
  } finally {
    configLoading.value = false
  }
}

/* ==================== 字段规则（身份字段只读由接口决定） ==================== */
const { ruleOf } = useFieldRules({
  productType: computed(() => productDetail.value?.basic.productType ?? ''),
  stage: 'PARAM',
  contextValues: formValues,
})

const identityValues = computed<Record<string, string>>(() => ({
  productName: productDetail.value?.basic.productName ?? '',
  productShortName: productDetail.value?.basic.productShortName ?? '',
  productType: productTypeDict.labelOf(productDetail.value?.basic.productType),
  catalogNodeId:
    productDetail.value?.basic.productCatalogName ??
    productDetail.value?.basic.productCatalogId ??
    '',
  businessLine: businessLineDict.labelOf(state.value?.businessLine),
}))

/** 身份字段展示值：本地未被规则放行编辑时回落到详情值 */
function identityValue(code: string): string {
  const v = formValues[code]
  return v == null || v === '' ? identityValues.value[code] ?? '' : String(v)
}

/* ==================== 额度分层（只读） ==================== */
const quota = ref<QuotaSummary | null>(null)
const quotaLoading = ref(false)
const quotaError = ref<AppError | null>(null)

async function loadQuota() {
  if (!selectedProductId.value) {
    quota.value = null
    return
  }
  quotaLoading.value = true
  quotaError.value = null
  try {
    const res = await v2Api.quotaSummary(selectedProductId.value)
    quota.value = res.data ?? null
  } catch (e) {
    quotaError.value = e as AppError
    quota.value = null
  } finally {
    quotaLoading.value = false
  }
}

/* ==================== 写动作（统一动作接口 §2.4 / §3） ==================== */
/** 附件表整表重载标记：动作成功后自增 key，触发组件重新拉取 1+9 文件 */
const attachmentReloadKey = ref(0)

/** 动作成功后刷新状态、参数与附件数据 */
async function reloadAfterAction() {
  await reloadState()
  await loadProduct()
  attachmentReloadKey.value += 1
}

async function handleAction(action: AllowedAction) {
  const productId = selectedProductId.value
  if (!productId) return

  // publish-param 除 paramVersionId 外还需 approvalNo（仅内网），页面暂无该值来源，不臆造
  if (action.code === 'publish-param') {
    // TODO(第三轮：publish-param 的 approvalNo 待审批/后端下发)
    return
  }

  // rollback-param 需先选定目标版本，状态卡入口没有版本选择器
  if (action.code === 'rollback-param') {
    // TODO(第三轮：rollback-param 需 targetVersionId，待补充目标版本选择器)
    return
  }

  const params: Record<string, unknown> = {}
  // 参数版本类动作：§3 要求携带 paramVersionId
  if (action.code === 'complete-param' || action.code === 'lock-param') {
    const paramVersionId = state.value?.currentParamVersion?.versionId
    if (!paramVersionId) {
      toastWarning('当前产品暂无参数版本，无法执行该动作')
      return
    }
    params.paramVersionId = paramVersionId
  }

  const res = await run(productId, action, {
    expectedVersion: state.value?.version,
    params,
  })
  if (!res.ok) return
  await reloadAfterAction()
}

function handleAttachmentAction(payload: { item: SaleFileItem; action: AllowedAction }) {
  // verify-attachment：§3 要求 itemCode / fileId / result，result 合法取值清单未定义
  if (payload.action.code === 'verify-attachment') {
    // TODO(第三轮：verify-attachment 的 result 取值待后端下发)
    toastWarning(`「${payload.action.label}」的 result 取值待后端下发，暂无法提交`)
    return
  }
  // waive-attachment：§3 要求 itemCode / reason / approvalRef，页面暂无输入来源
  if (payload.action.code === 'waive-attachment') {
    // TODO(第三轮：waive-attachment 需 reason + approvalRef，页面暂无输入来源)
    toastWarning(`「${payload.action.label}」缺少 reason / approvalRef 输入，暂无法提交`)
    return
  }
  // 其余附件动作（生成 / 上传等）§3 未下发 payload 关键字段，暂不调用
}

/* ==================== 进度统计 ==================== */
const totalFields = computed(() => visibleGroups.value.reduce((s, g) => s + g.fields.length, 0))
const filledFields = computed(() => {
  let n = 0
  for (const g of visibleGroups.value) {
    for (const f of g.fields) {
      const v = formValues[f.key]
      if (v !== undefined && v !== null && v !== '' && !(Array.isArray(v) && v.length === 0)) n++
    }
  }
  return n
})

/* ==================== 保存 ==================== */
async function handleSave() {
  if (!selectedProductId.value) {
    toastWarning('请先选择产品')
    return
  }
  const keys = new Set<string>()
  for (const set of fieldConfig.value?.featureSets ?? []) {
    for (const f of set.fields ?? []) keys.add(f.key)
  }

  const fields: Record<string, unknown> = {}
  for (const k of keys) {
    const v = formValues[k]
    if (v == null || v === '') {
      fields[k] = null
    } else if (Array.isArray(v)) {
      fields[k] = v.map(String).filter(Boolean).join(',')
    } else {
      fields[k] = String(v)
    }
  }

  await withSubmit(async () => {
    try {
      await productApi.saveInfo(selectedProductId.value, fields)
      toastSuccess('保存成功')
      await loadProduct()
    } catch (e) {
      toastError((e as AppError).message || '保存失败')
    }
  })
}

/* ==================== 克隆 ==================== */
function openClone() {
  cloneSourceId.value = ''
  cloneOverwrite.value = false
  showCloneModal.value = true
}

async function handleClone() {
  if (!cloneSourceId.value) {
    toastWarning('请选择源产品')
    return
  }
  if (cloneSourceId.value === selectedProductId.value) {
    toastWarning('源产品不能与当前产品相同')
    return
  }
  await withSubmit(async () => {
    try {
      const srcRes = await productApi.getInfo(cloneSourceId.value)
      const src = srcRes.data ?? {}
      const fields: Record<string, unknown> = {}
      for (const [k, v] of Object.entries(src)) {
        if (v == null || v === '') continue
        if (!cloneOverwrite.value && formValues[k]) continue
        fields[k] = v
      }
      if (Object.keys(fields).length === 0) {
        toastWarning('源产品无可复制的信息')
        return
      }
      await productApi.saveInfo(selectedProductId.value, fields)
      toastSuccess('克隆成功')
      showCloneModal.value = false
      await loadProduct()
    } catch (e) {
      toastError((e as Error).message || '克隆失败')
    }
  })
}

/* ==================== 组件映射 ==================== */
function getComponentType(field: FullFieldMeta): string {
  return field.type
}

/* ==================== 返回详情 ==================== */
function goDetail() {
  if (selectedProductId.value) {
    router.push({ name: ROUTE_NAMES.PRODUCT_DETAIL, params: { id: selectedProductId.value } })
  }
}

/* ==================== 初始化 ==================== */
async function autoPickFirst() {
  if (selectedProductId.value) return
  try {
    const res = await productApi.page({
      pageNum: '1', pageSize: '1', productStatus: 'REVIEWED',
      lifecycleStage: 'ISSUE_PREPARING',
      approvalStatus: 'APPROVED'
    })
    const first = res.records?.[0]
    if (first) selectedProductId.value = first.id
  } catch {

  }
}

onMounted(() => {
  void autoPickFirst()
})
</script>

<template>
  <div class="au-page param-view">
    <header class="au-page-header">
      <nav class="au-breadcrumb">
        <a class="au-breadcrumb-link" @click="router.push({ name: 'product-board' })">产品中心</a>
        <span class="au-breadcrumb-sep">›</span>
        <span class="au-breadcrumb-current">产品信息补充</span>
        <span class="au-breadcrumb-meta">
          已填 {{ filledFields }} / {{ totalFields }} 字段
        </span>
      </nav>
      <div class="au-actions">
        <ProductPicker v-model="selectedProductId" placeholder="请选择产品" :filter="{
          productStatus: 'REVIEWED',
          lifecycleStage: 'ISSUE_PREPARING',
          approvalStatus: 'APPROVED'
        }" />
        <button class="au-btn-ghost" type="button" :disabled="!selectedProductId" @click="openClone">
          克隆
        </button>
        <button v-if="selectedProductId" class="au-btn-ghost" type="button" @click="goDetail">
          产品详情
        </button>
        <button v-if="selectedProductId" class="au-btn-primary" type="button" :disabled="submitting"
          @click="handleSave">
          {{ submitting ? '保存中…' : '保存' }}
        </button>
      </div>
    </header>

    <EmptyState v-if="!selectedProductId" title="请先选择产品" />

    <Loading v-else-if="loading" text="加载产品信息…" />
    <ErrorState v-else-if="error" :error="error" @retry="loadProduct" />

    <template v-else-if="productDetail">
      <!-- 顶部信息条 -->
      <section class="param-header-bar">
        <div class="param-header-bar__main">
          <h1 class="param-header-bar__title">{{ productDetail.basic.productName }}</h1>
          <span class="param-header-bar__code">{{ productDetail.basic.productCode }}</span>
          <span class="param-header-bar__tag">{{ productDetail.basic.productType }}</span>
          <span v-if="currencyCode !== 'CNY'" class="param-header-bar__tag">
            {{ currencyCode }}
          </span>
        </div>
        <div class="param-header-bar__search">
          <input v-model="searchText" class="param-search" type="text" placeholder="搜索字段名 / 分组名" />
        </div>
      </section>

      <!-- 只读状态区：状态、阻断原因全部由接口下发的 state 驱动 -->
      <section class="param-state">
        <ProductStateCell :state="state" :loading="stateLoading" show-blocking @action="handleAction" />
        <GuardErrorAlert v-if="guardErrors.length" :errors="guardErrors" title="动作前置条件未满足" class="param-state__guard" />
      </section>

      <!-- 进度条 -->
      <div class="param-progress">
        <div class="param-progress__bar">
          <div class="param-progress__fill" :style="{ width: `${(filledFields / (totalFields || 1)) * 100}%` }"></div>
        </div>
        <span class="param-progress__text">{{ filledFields }} / {{ totalFields }}</span>
      </div>

      <!-- 身份信息：只读状态由字段规则接口 readonly 决定，前端不硬编码 -->
      <section class="param-identity">
        <div class="param-group__head">
          <h2 class="param-group__title">身份信息</h2>
          <span class="param-group__desc">只读状态由字段规则接口返回</span>
        </div>
        <div class="param-group__grid">
          <div class="param-field">
            <label class="param-field__label">产品名称</label>
            <!-- TODO(第3轮：字段编码以 excel 为准) -->
            <TextInput :model-value="identityValue('productName')" :disabled="ruleOf('productName')?.readonly === true"
              @update:model-value="(v) => (formValues.productName = v)" />
          </div>
          <div class="param-field">
            <label class="param-field__label">产品简称</label>
            <!-- TODO(第3轮：字段编码以 excel 为准) -->
            <TextInput :model-value="identityValue('productShortName')"
              :disabled="ruleOf('productShortName')?.readonly === true"
              @update:model-value="(v) => (formValues.productShortName = v)" />
          </div>
          <div class="param-field">
            <label class="param-field__label">产品类型</label>
            <!-- TODO(第3轮：字段编码以 excel 为准) -->
            <TextInput :model-value="identityValue('productType')" :disabled="ruleOf('productType')?.readonly === true"
              @update:model-value="(v) => (formValues.productType = v)" />
          </div>
          <div class="param-field">
            <label class="param-field__label">产品目录</label>
            <!-- TODO(第3轮：字段编码以 excel 为准) -->
            <TextInput :model-value="identityValue('catalogNodeId')"
              :disabled="ruleOf('catalogNodeId')?.readonly === true"
              @update:model-value="(v) => (formValues.catalogNodeId = v)" />
          </div>
          <div class="param-field">
            <label class="param-field__label">业务条线</label>
            <!-- TODO(第3轮：字段编码以 excel 为准) -->
            <TextInput :model-value="identityValue('businessLine')"
              :disabled="ruleOf('businessLine')?.readonly === true"
              @update:model-value="(v) => (formValues.businessLine = v)" />
          </div>
        </div>
      </section>

      <!-- 参数版本快照（审批锁定 / 变更新版本，只作追溯） -->
      <section class="param-versions">
        <div class="param-versions__head">
          <h2 class="param-versions__title">参数版本</h2>
          <span class="param-versions__hint">
            审批时锁定版本，变更时基于已发布版本生成新版本；此处仅作追溯，不回写旧版本
          </span>
          <button class="au-btn-text" type="button" :disabled="versionsLoading" @click="loadVersions">
            {{ versionsLoading ? '加载中…' : '刷新版本' }}
          </button>
        </div>
        <div v-if="currentParamVersion" class="param-version-current">
          <span class="param-version-current__label">当前版本</span>
          <span class="param-version-current__no">v{{ currentParamVersion.no }}</span>
          <StatusTag :theme="(versionStatusDict.themeOf(currentParamVersion.status) as any)">
            {{ versionStatusDict.labelOf(currentParamVersion.status) }}
          </StatusTag>
          <span v-if="currentParamVersion.publishedAt" class="param-version-current__date">
            {{ currentParamVersion.publishedAt }}
          </span>
        </div>
        <div v-if="versions.length === 0" class="param-versions__empty">
          暂无版本快照，保存参数后将由后端生成
        </div>
        <ul v-else class="param-versions__list">
          <li v-for="v in versions" :key="v.id" class="param-version" :class="{ 'is-current': isCurrentVersion(v) }">
            <span class="param-version__no">{{ v.versionNo }}</span>
            <span class="param-version__label">{{ v.versionLabel || '—' }}</span>
            <span class="param-version__type">{{ v.snapshotType }}</span>
            <span class="param-version__date">{{ v.createdAt || '—' }}</span>
            <button class="link-btn" type="button" @click="handleRollback(v)">基于此版本回滚</button>
          </li>
        </ul>
      </section>

      <!-- 分组字段（字段集来自后端 feature-config，按产品类型差异化） -->
      <Loading v-if="configLoading" text="加载字段配置…" />
      <ErrorState v-else-if="configError" :error="configError"
        @retry="loadFieldConfig(productDetail.basic.productType)" />
      <EmptyState v-else-if="visibleGroups.length === 0" title="该产品类型暂无字段配置"
        description="请由后端 feature-config 下发该产品类型的字段集" />
      <template v-else>
        <div v-for="group in visibleGroups" :key="group.key" class="param-group">
          <div class="param-group__head">
            <h2 class="param-group__title">{{ group.label }}</h2>
            <span class="param-group__desc">{{ group.description }}</span>
            <span class="param-group__count">{{ group.fields.length }} 项</span>
          </div>
          <div class="param-group__grid">
            <div v-for="field in group.fields" :key="field.key" class="param-field"
              :class="{ 'is-required': field.required }">
              <label class="param-field__label">
                {{ field.label }}<em v-if="field.required">*</em>
              </label>
              <!-- text -->
              <TextInput v-if="field.type === 'text'" :model-value="(formValues[field.key] as string) ?? ''"
                :max-length="field.maxLength" :placeholder="field.placeholder"
                @update:model-value="(v) => (formValues[field.key] = v)" />
              <!-- textarea -->
              <TextareaInput v-else-if="field.type === 'textarea'"
                :model-value="(formValues[field.key] as string) ?? ''" :max-length="field.maxLength" :rows="2"
                :placeholder="field.placeholder" @update:model-value="(v) => (formValues[field.key] = v)" />
              <!-- amount -->
              <AmountInput v-else-if="field.type === 'amount'" :model-value="(formValues[field.key] as string) ?? ''"
                :precision="field.precision ?? 2" @update:model-value="(v) => (formValues[field.key] = v)" />
              <!-- rate -->
              <RateInput v-else-if="field.type === 'rate'" :model-value="(formValues[field.key] as string) ?? ''"
                :precision="field.precision ?? 4" @update:model-value="(v) => (formValues[field.key] = v)" />
              <!-- percent -->
              <PercentInput v-else-if="field.type === 'percent'" :model-value="(formValues[field.key] as string) ?? ''"
                :precision="field.precision ?? 2" @update:model-value="(v) => (formValues[field.key] = v)" />
              <!-- integer -->
              <IntegerInput v-else-if="field.type === 'integer'" :model-value="(formValues[field.key] as string) ?? ''"
                @update:model-value="(v) => (formValues[field.key] = v)" />
              <!-- date -->
              <DatePicker v-else-if="field.type === 'date'" :model-value="(formValues[field.key] as string) ?? ''"
                @update:model-value="(v) => (formValues[field.key] = v)" />
              <!-- select -->
              <DictSelect v-else-if="field.type === 'select'" :model-value="(formValues[field.key] as string) ?? ''"
                :dict-code="field.dictCode ?? ''" :placeholder="field.placeholder ?? '请选择'" clearable
                @update:model-value="(v) => (formValues[field.key] = v)" />
              <!-- multiSelect -->
              <MultiSelect v-else-if="field.type === 'multiSelect'"
                :model-value="(formValues[field.key] as string[]) ?? []" :dict-code="field.dictCode ?? ''"
                :placeholder="field.placeholder ?? '请选择'" @update:model-value="(v) => (formValues[field.key] = v)" />
              <!-- switch -->
              <SwitchInput v-else-if="field.type === 'switch'"
                :model-value="(formValues[field.key] as 'TRUE' | 'FALSE') ?? 'FALSE'"
                @update:model-value="(v) => (formValues[field.key] = v)" />
              <!-- fallback -->
              <TextInput v-else :model-value="(formValues[field.key] as string) ?? ''"
                @update:model-value="(v) => (formValues[field.key] = v)" />
            </div>
          </div>
        </div>
      </template>

      <!-- 额度分层（只读展示，前端不做任何计算） -->
      <section class="param-quota">
        <div class="param-group__head">
          <h2 class="param-group__title">额度分层</h2>
          <span class="param-group__desc">产品 / 期次 / 渠道三层只读，数值由额度接口汇总</span>
          <button class="au-btn-text" type="button" :disabled="quotaLoading" @click="loadQuota">
            {{ quotaLoading ? '加载中…' : '刷新额度' }}
          </button>
        </div>
        <Loading v-if="quotaLoading" text="加载额度…" />
        <ErrorState v-else-if="quotaError" :error="quotaError" @retry="loadQuota" />
        <template v-else-if="quota">
          <div v-if="quota.control === false" class="param-quota__hint">当前产品不控制额度</div>
          <div class="param-quota__layers">
            <div class="param-quota__layer">
              <h3 class="param-quota__title">产品层</h3>
              <dl class="param-quota__list">
                <div>
                  <dt>总额度</dt>
                  <dd>{{ quota.product.totalAmount }} {{ quota.product.unit }}</dd>
                </div>
                <div>
                  <dt>已用额度</dt>
                  <dd>{{ quota.product.usedAmount }} {{ quota.product.unit }}</dd>
                </div>
                <div>
                  <dt>可用额度</dt>
                  <dd>{{ quota.product.availableAmount }} {{ quota.product.unit }}</dd>
                </div>
                <div v-if="quota.product.warnThreshold">
                  <dt>预警阈值</dt>
                  <dd>{{ quota.product.warnThreshold }}</dd>
                </div>
              </dl>
            </div>
            <div class="param-quota__layer">
              <h3 class="param-quota__title">期次层</h3>
              <ul class="param-quota__rows">
                <li v-for="i in quota.issues" :key="i.issueId" class="param-quota__row">
                  <span class="param-quota__name">{{ i.issueId }}</span>
                  <span class="param-quota__amount">
                    总 {{ i.totalAmount }} · 已用 {{ i.usedAmount }} · 可用 {{ i.availableAmount }}
                  </span>
                  <StatusTag v-if="i.status" :theme="(issueStatusDict.themeOf(i.status) as any)">
                    {{ issueStatusDict.labelOf(i.status) }}
                  </StatusTag>
                </li>
                <li v-if="!quota.issues.length" class="param-quota__empty">—</li>
              </ul>
            </div>
            <div class="param-quota__layer">
              <h3 class="param-quota__title">渠道层</h3>
              <ul class="param-quota__rows">
                <li v-for="c in quota.channels" :key="c.channelCode" class="param-quota__row">
                  <span class="param-quota__name">{{ c.channelCode }}</span>
                  <span class="param-quota__amount">
                    分配 {{ c.allocAmount }} · 已用 {{ c.usedAmount }} · 可用 {{ c.availableAmount }}
                  </span>
                </li>
                <li v-if="!quota.channels.length" class="param-quota__empty">—</li>
              </ul>
            </div>
          </div>
        </template>
        <EmptyState v-else title="暂无额度数据" />
      </section>

      <!-- 1+9 附件：只展示后端 summary，页面不自己统计 -->
      <section class="param-attachments">
        <div class="param-group__head">
          <h2 class="param-group__title">1+9 附件</h2>
          <span class="param-group__desc">汇总结果由销售文件接口返回，前端只展示</span>
        </div>
        <AttachmentItemTable :key="attachmentReloadKey" :product-id="selectedProductId"
          :param-version-id="currentParamVersionId" readonly @action="handleAttachmentAction" />
      </section>

      <!-- 底部保存 -->
      <footer class="param-footer">
        <button class="au-btn-ghost" type="button" @click="selectedProductId = ''">清空选择</button>
        <button class="au-btn-primary" type="button" :disabled="submitting" @click="handleSave">
          {{ submitting ? '保存中…' : '保存全部参数' }}
        </button>
      </footer>
    </template>

    <!-- 克隆弹窗 -->
    <Modal v-model:open="showCloneModal" title="从其他产品克隆参数" width="500px">
      <div class="clone-hint">
        克隆将把源产品的所有 feature-* 字段复制到当前产品。只复制有值的字段。
      </div>
      <FormItem label="源产品" required>
        <ProductPicker v-model="cloneSourceId" placeholder="请选择要克隆的产品" />
      </FormItem>
      <FormItem label="覆盖已有值">
        <select v-model="cloneOverwrite" class="form-input">
          <option :value="false">仅填充空字段（保留已有值）</option>
          <option :value="true">覆盖全部字段</option>
        </select>
      </FormItem>
      <template #footer>
        <button class="au-btn-ghost" type="button" @click="showCloneModal = false">取消</button>
        <button class="au-btn-primary" type="button" :disabled="submitting" @click="handleClone">
          {{ submitting ? '克隆中…' : '确认克隆' }}
        </button>
      </template>
    </Modal>
  </div>
</template>

<style scoped>
.param-view {
  padding: 32px 36px 40px;
  max-width: 1500px;
}

/* 顶部信息条 */
.param-header-bar {
  display: flex;
  align-items: center;
  gap: 20px;
  padding: 16px 20px;
  margin-bottom: 16px;
  background: var(--bg-panel, #fff);
  border: 1px solid var(--border, #eae7f0);
  border-radius: 8px;
}

.param-header-bar__main {
  display: flex;
  align-items: baseline;
  gap: 12px;
  flex: 1;
  min-width: 0;
  flex-wrap: wrap;
}

.param-header-bar__title {
  margin: 0;
  font-size: 18px;
  font-weight: 700;
  color: var(--text-primary, #23202e);
}

.param-header-bar__code {
  font-size: 12px;
  color: var(--text-tertiary, #8a8699);
  font-variant-numeric: tabular-nums;
}

.param-header-bar__tag {
  padding: 1px 8px;
  border-radius: 10px;
  background: var(--primary-soft, rgba(108, 92, 231, 0.08));
  color: var(--primary, #6c5ce7);
  font-size: 11px;
  font-weight: 600;
}

.param-header-bar__search {
  flex-shrink: 0;
}

.param-search {
  height: 34px;
  width: 260px;
  padding: 0 12px;
  border: 1px solid var(--border, #eae7f0);
  border-radius: 6px;
  font-size: 13px;
  font-family: inherit;
  outline: none;
}

.param-search:focus {
  border-color: var(--primary, #6c5ce7);
  box-shadow: 0 0 0 3px rgba(108, 92, 231, 0.12);
}

/* 进度条 */
.param-progress {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 0 20px;
  margin-bottom: 24px;
}

.param-progress__bar {
  flex: 1;
  height: 6px;
  border-radius: 3px;
  background: var(--border-soft, #f0ecf8);
  overflow: hidden;
}

.param-progress__fill {
  height: 100%;
  border-radius: 3px;
  background: linear-gradient(90deg, #6c5ce7, #a78bfa);
  transition: width 0.4s cubic-bezier(0.22, 1, 0.36, 1);
}

.param-progress__text {
  font-size: 12px;
  font-weight: 600;
  color: var(--primary, #6c5ce7);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}

/* 分组 */
.param-group {
  margin-bottom: 24px;
  background: var(--bg-panel, #fff);
  border: 1px solid var(--border, #eae7f0);
  border-radius: 10px;
  padding: 20px;
}

.param-group__head {
  display: flex;
  align-items: baseline;
  gap: 12px;
  padding-bottom: 14px;
  margin-bottom: 18px;
  border-bottom: 1px solid var(--border-soft, #f0ecf8);
}

.param-group__title {
  margin: 0;
  font-size: 15px;
  font-weight: 700;
  color: var(--text-primary, #23202e);
  display: flex;
  align-items: center;
  gap: 8px;
}

.param-group__title::before {
  content: '';
  width: 3px;
  height: 14px;
  border-radius: 2px;
  background: linear-gradient(180deg, #6c5ce7, #8a56c6);
}

.param-group__desc {
  flex: 1;
  font-size: 12px;
  color: var(--text-tertiary, #8a8699);
}

.param-group__count {
  font-size: 11px;
  color: var(--text-tertiary, #8a8699);
  font-variant-numeric: tabular-nums;
}

.param-group__grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px 20px;
}

.param-field {
  display: flex;
  flex-direction: column;
  gap: 6px;
  min-width: 0;
}

.param-field__label {
  font-size: 12px;
  font-weight: 500;
  color: var(--text-secondary, #5a5a7a);
  display: flex;
  align-items: center;
  gap: 3px;
}

.param-field__label em {
  color: #dc2626;
  font-style: normal;
}

/* 底部 */
.param-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding-top: 24px;
  margin-top: 24px;
  border-top: 1px solid var(--border, #eae7f0);
}

/* 克隆弹窗 */
.clone-hint {
  padding: 10px 14px;
  margin-bottom: 16px;
  background: rgba(108, 92, 231, 0.06);
  border: 1px solid rgba(108, 92, 231, 0.15);
  border-radius: 6px;
  font-size: 12px;
  color: var(--text-secondary, #5a5a7a);
  line-height: 1.6;
}

.form-input {
  width: 100%;
  height: 36px;
  padding: 0 12px;
  border: 1px solid var(--border, #eae7f0);
  border-radius: 6px;
  background: var(--bg-panel, #fff);
  color: var(--text-primary, #23202e);
  font-size: 13px;
  outline: none;
  box-sizing: border-box;
  font-family: inherit;
}

@media (max-width: 1180px) {
  .param-group__grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .param-header-bar {
    flex-direction: column;
    align-items: stretch;
  }

  .param-search {
    width: 100%;
  }
}

@media (max-width: 720px) {
  .param-group__grid {
    grid-template-columns: 1fr;
  }
}

/* 参数版本 */
.param-versions {
  margin-bottom: 20px;
  padding: 14px 18px;
  background: var(--bg-panel, #fff);
  border: 1px solid var(--border, rgba(124, 92, 220, 0.16));
  border-radius: var(--radius-panel, 6px);
}

.param-versions__head {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.param-versions__title {
  margin: 0;
  font-size: 13.5px;
  font-weight: 600;
  color: var(--text-primary, #23202e);
}

.param-versions__hint {
  flex: 1;
  min-width: 220px;
  font-size: 11.5px;
  color: var(--text-tertiary, #8a8699);
}

.param-versions__empty {
  padding: 14px 0 4px;
  font-size: 12px;
  color: var(--text-tertiary, #8a8699);
}

.param-versions__list {
  margin: 10px 0 0;
  padding: 0;
  list-style: none;
}

.param-version {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 7px 0;
  border-top: 1px dashed var(--border, rgba(124, 92, 220, 0.12));
  font-size: 12px;
  color: var(--text-secondary, #5a5a7a);
  flex-wrap: wrap;
}

.param-version__no {
  font-weight: 600;
  color: var(--text-primary, #23202e);
  font-variant-numeric: tabular-nums;
}

.param-version__type {
  padding: 1px 8px;
  border-radius: 10px;
  background: var(--bg-subtle, #f0ecf8);
  color: var(--text-tertiary, #8a8699);
}

.param-version__date {
  color: var(--text-tertiary, #8a8699);
  font-variant-numeric: tabular-nums;
}

/* 只读状态区 */
.param-state {
  margin-bottom: 20px;
  padding: 14px 18px;
  background: var(--bg-panel, #fff);
  border: 1px solid var(--border, rgba(124, 92, 220, 0.16));
  border-radius: var(--radius-panel, 6px);
}

.param-state__guard {
  margin-top: 12px;
}

/* 身份信息 */
.param-identity {
  margin-bottom: 20px;
  padding: 18px 20px;
  background: var(--bg-panel, #fff);
  border: 1px solid var(--border, #eae7f0);
  border-radius: 10px;
}

/* 当前版本条 */
.param-version-current {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 10px;
  padding: 6px 10px;
  border-radius: 6px;
  background: var(--bg-subtle, #f0ecf8);
  font-size: 12px;
}

.param-version-current__label {
  color: var(--text-tertiary, #8a8699);
}

.param-version-current__no {
  font-weight: 600;
  color: var(--text-primary, #23202e);
  font-variant-numeric: tabular-nums;
}

.param-version-current__date {
  color: var(--text-tertiary, #8a8699);
  font-variant-numeric: tabular-nums;
}

.param-version.is-current {
  border-left: 3px solid var(--primary, #6c5ce7);
  padding-left: 8px;
  background: var(--primary-soft, rgba(108, 92, 231, 0.08));
}

/* 额度分层 */
.param-quota,
.param-attachments {
  margin-bottom: 20px;
  padding: 18px 20px;
  background: var(--bg-panel, #fff);
  border: 1px solid var(--border, #eae7f0);
  border-radius: 10px;
}

.param-quota__hint {
  margin-bottom: 12px;
  font-size: 12px;
  color: var(--text-tertiary, #8a8699);
}

.param-quota__layers {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
}

.param-quota__layer {
  padding: 12px 14px;
  border: 1px solid var(--border, #eae7f0);
  border-radius: 8px;
  background: var(--bg-subtle, #faf8ff);
  min-width: 0;
}

.param-quota__title {
  margin: 0 0 10px;
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary, #23202e);
}

.param-quota__list {
  margin: 0;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.param-quota__list div {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  font-size: 12px;
}

.param-quota__list dt {
  color: var(--text-tertiary, #8a8699);
}

.param-quota__list dd {
  margin: 0;
  color: var(--text-primary, #23202e);
  font-variant-numeric: tabular-nums;
}

.param-quota__rows {
  margin: 0;
  padding: 0;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.param-quota__row {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  font-size: 12px;
}

.param-quota__name {
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: 11px;
  color: var(--text-primary, #23202e);
}

.param-quota__amount {
  color: var(--text-secondary, #5a5a7a);
  font-variant-numeric: tabular-nums;
}

.param-quota__empty {
  font-size: 12px;
  color: var(--text-tertiary, #8a8699);
}

@media (max-width: 1180px) {
  .param-quota__layers {
    grid-template-columns: 1fr;
  }
}

.link-btn {
  margin-left: auto;
  border: 0;
  background: transparent;
  padding: 0;
  font-size: 12px;
  color: var(--primary, #6c5ce7);
  cursor: pointer;
  font-family: inherit;
}

.link-btn:hover {
  color: var(--primary-hover, #5a4dbb);
}
</style>
