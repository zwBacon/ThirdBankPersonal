<script setup lang="ts">
// [重写 v2.5.0] P3 新建产品向导 · Schema 驱动 + 前端必填校验
// 变更：
//   ① 目录下拉修复（flatten 返回完整信息，不再依赖 findCatalogNode）
//   ② 步骤条改用 StepBar 渲染 featureConfig.steps（不依赖 wizard）
//   ③ 下一步前校验当前步骤必填（visibleWhen / requiredWhen 前端求值）
//   ④ 必填前置展示（currentFieldsWithRequired 动态标记 required）
//   ⑤ 文档模板前置选择（顶部区域）；Step 4 手动指定模板已删除
//   ⑥ 审批流弹窗移除（走 approvalRouteTemplate 字段 → flowId）
import { computed, nextTick, onActivated, onMounted, reactive, ref, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useMessage } from '@/composables/useMessage'
import { useSubmit } from '@/composables/useSubmit'
import { useFieldRules } from '@/composables/useFieldRules'
import { useNextCode } from '@/modules/product-center/composables/useNextCode'
import {
  productApi,
  templateApi,
  approvalFlowApi,
} from '@/modules/product-center/api/product-center'
import { v2Api } from '@/modules/product-center/api/v2'
import { catalogApi } from '@/modules/product-center/api/catalog'
import { useProductAction } from '@/modules/product-center/composables/useProductAction'
import GuardErrorAlert from '@/modules/product-center/components/GuardErrorAlert.vue'
import type { CatalogNode } from '@/modules/product-center/types/catalog'
import type { ApprovalFlow } from '@/modules/product-center/types/approval'
import type {
  Condition,
  ConditionGroup,
  FeatureConfig,
  ProductFieldConfig,
  StepConfig,
  VisibleOnMode,
} from '@/modules/product-center/types/feature-config'
import type {
  ProductCreateReq,
  ProductType,
  RiskLevel,
  ProductCategory,
} from '@/modules/product-center/types/product'
import { SchemaForm } from '@/components/schema'
import { DictSelect } from '@/components/form'
import Loading from '@/components/Loading.vue'
import ErrorState from '@/components/ErrorState.vue'
import WizardSteps from '@/components/WizardSteps.vue'
import type { AppError } from '@/types/api'
import ClearableSelect from '@/components/ClearableSelect.vue'
import Modal from '@/components/Modal.vue'
import { labelOfByDict, preloadDicts } from '@/composables/useDict'
import Countdown from '@/components/Countdown.vue'

const router = useRouter()
const route = useRoute()
const { success: toastSuccess, warning: toastWarning, error: toastError } = useMessage()
const { submitting, withSubmit } = useSubmit()
const { guardErrors } = useProductAction()

/* ==================== 状态 ==================== */
const configLoading = ref(false)
const configError = ref<AppError | null>(null)
const featureConfig = ref<FeatureConfig | null>(null)
const productType = ref<ProductType | ''>('')
const currentStep = ref(0)
const formValues = reactive<Record<string, unknown>>({})

/**
 * 币种 ↔ 是否涉及外币 联动：
 * - 切到「否」：suitCurrency 强制为 CNY（原值非 CNY 时提示用户）
 * - 切到「是」：不动（用户自行选择）
 *
 * 与 SchemaRegistry 的 conditionalDict 配合：
 *   - Schema 决定「下拉能选什么」
 *   - 本 watch 决定「已选值是否需要修正」
 */
watch(
  () => formValues.involveForeignCurrency,
  (newVal, oldVal) => {
    // 只处理"切到否"的场景；未初始化 / 初次进入不触发提示
    const isNo = newVal === 'FALSE' || newVal === false
    if (!isNo) return
    // 避免初次渲染（oldVal 也是空）时骚扰用户
    const isFirstInit = oldVal == null || oldVal === ''
    if (isFirstInit) {
      // 首次初始化：静默设为 CNY
      if (!formValues.suitCurrency) formValues.suitCurrency = 'CNY'
      return
    }
    // 用户主动切到"否"：若原币种非 CNY，自动修正并提示
    const current = formValues.suitCurrency
    if (current && current !== 'CNY') {
      formValues.suitCurrency = 'CNY'
      toastWarning(`「是否涉及外币」为否时，适用币种已自动调整为人民币（原：${current}）`)
    } else if (!current) {
      // 用户清空了币种再切"否"：补 CNY
      formValues.suitCurrency = 'CNY'
    }
  },
)

const fieldErrors = reactive<Record<string, string>>({})

/** 草稿最近保存时间（本页保存 / 详情回填） */
const lastSavedAt = ref('')

/** 加载前的占位 5 步（与 WizardStateService.STEPS 对齐，纯展示） */
const PLACEHOLDER_STEPS = [
  { key: 'STEP_1_IDENTITY', label: '基础与分类信息' },
  { key: 'STEP_2_CLASSIFICATION', label: '发行与期限信息' },
  { key: 'STEP_3_SUITABILITY', label: '金额与额度信息' },
  { key: 'STEP_4_ISSUANCE', label: '利率与计息信息' },
  { key: 'STEP_5_COMPLIANCE', label: '支取、续存与类型专属' },
]

/** 传给 SchemaForm 的 featureSets（缓存引用，避免每次渲染重建） */
const schemaFeatureSets = computed(() => [
  {
    setCode: 'biz' as const,
    setName: '',
    fields: currentFieldsWithRequired.value,
  },
])

const displaySteps = computed(() =>
  stepBarSteps.value.length > 0 ? stepBarSteps.value : PLACEHOLDER_STEPS,
)

const productId = computed<string>(() => {
  const raw = route.params.id ?? route.query.id
  if (Array.isArray(raw)) return raw[0] ?? ''
  return raw ? String(raw) : ''
})

/** 是否“编辑草稿”模式（带 id 进入） */
const isEditMode = computed(() => !!productId.value)

/** 编辑草稿时使用的产品编码（取库内原编码，不再预占新编码） */
const draftCode = ref('')

/**
 * 首次保存草稿后记住的草稿 id。
 * 保存成功后<b>留在当前页</b>继续编辑，后续保存直接走更新接口，不再 POST 建品。
 */
const savedDraftId = ref('')

/** 当前草稿 id：路由带入（编辑草稿）或本页首次保存后返回 */
const currentDraftId = computed(() => productId.value || savedDraftId.value)

/** 是否已存在草稿记录（存在则后续保存走更新、且不再刷新编码） */
const hasDraft = computed(() => !!currentDraftId.value)

/** 草稿回填中（避免 productType watch 清空目录/表单） */
let hydratingDraft = false

// KeepAlive 下路由 id 变化：进入编辑草稿 → 重新回填；回到新建 → 清空上一条草稿的残留
watch(productId, (id) => {
  if (id) {
    // 切到别的草稿时清掉「本页刚保存」标记，确保下次仍会真正回读
    if (id !== savedDraftId.value) savedDraftId.value = ''
    void loadDraftDetail()
    return
  }
  // 空白新建：彻底清除上一份草稿的身份（编码 / id / 保存时间），重新占用新的产品编码
  savedDraftId.value = ''
  draftCode.value = ''
  lastSavedAt.value = ''
  hydratingDraft = false
  nextCode.reset()
  resetAll()
  productType.value = ''
})

/* ==================== 预占产品编码 ==================== */
const nextCode = useNextCode(productType, false)

const productCode = nextCode.code
const aliveTimes = nextCode.aliveTimes

/** 当前提交用的产品编码（草稿已有编码时优先用草稿编码） */
const effectiveCode = computed(() => draftCode.value || productCode.value)

/** 预占编码是否已生效（兼容 reserved 是 ref 或普通值两种写法） */
const codeReserved = computed(() => {
  const r = nextCode.reserved as unknown as { value?: unknown } | boolean | undefined
  const reserved = typeof r === 'boolean' ? r : Boolean((r as { value?: unknown })?.value)
  return reserved && !!productCode.value
})

/** 编码刷新中（防抖 + 禁止提交旧编码） */
const refreshingCode = ref(false)

/** 刷新中禁止保存/提交，避免带着即将失效的编码提交 */
function isCodeBlocked(): boolean {
  return refreshingCode.value
}

/**
 * 刷新预占编码：<b>仅由用户手动点击或倒计时到期触发</b>。
 * 与产品类型切换、上一步/下一步、字段修改完全解耦（切换类型不会重置倒计时）。
 */
async function refreshCodeOnExpire() {
  if (refreshingCode.value || !productType.value) return
  // 草稿编码已落库，不再刷新
  if (hasDraft.value) return

  refreshingCode.value = true
  const prevCode = productCode.value
  try {
    await nextCode.forceReserve()
    if (productCode.value) formValues.productCode = productCode.value
    if (prevCode && productCode.value && prevCode !== productCode.value) {
      toastWarning('产品编码已刷新')
    }
  } catch (e) {
    console.error('[refreshCodeOnExpire] 预占编码刷新失败', e)
    toastError('预占编码刷新失败，请点击有效期重试')
  } finally {
    refreshingCode.value = false
  }
}

// ✅ 预占编码变化 → 同步到 formValues.productCode（产品代码 readonly 字段展示）
watch(
  productCode,
  (code) => {
    if (code && !hasDraft.value) {
      formValues.productCode = code
    }
  },
  { immediate: true },
)

/* ==================== 字段规则（POST /v2/product-field-rules）==================== */
const { rulesByCode } = useFieldRules({
  productType: computed<string>(() => productType.value),
  stage: 'CREATE',
  contextValues: formValues,
})

function onProductTypeChange(v: string) {
  const next = (v || '') as ProductType | ''
  if (next === productType.value) return
  resetAll()
  productType.value = next
  if (next) formValues.productType = next
  // 后续由 watch(productType) 触发加载
}

/** 产品类型变更时：清空所有依赖状态，回到第 1 步 */
function resetAll() {
  // 清空已选目录 / 模板
  productCatalogId.value = ''
  docTemplateId.value = ''
  // 清空选项（等新的 productType 加载后再填）
  catalogOptions.value = []
  catalogTree.value = []
  docTemplateOptions.value = []
  // 清空表单值
  Object.keys(formValues).forEach((k) => delete formValues[k])
  // 清空校验错误
  Object.keys(fieldErrors).forEach((k) => delete fieldErrors[k])
  // ✅ 清空模板标记（快照已在 docTemplateId watch 里回退）
  Object.keys(templateMarks).forEach((k) => delete templateMarks[k])
  templateSnapshot = null
  // 回到第 1 步
  currentStep.value = 0
  // ✅ 不释放本次新建已预占的编码：切换产品类型 / 返回上一步都复用同一个编码
  const code = effectiveCode.value || productCode.value
  if (code) formValues.productCode = code
}

/* ==================== 产品目录（统一分类树，必选） ==================== */
interface CatalogOption {
  id: string
  value: string
  label: string
  leafFlag?: 'TRUE' | 'FALSE'
  mappingComplete?: boolean
  productTypeMapping?: string
  majorCategory?: string
  subCategory?: string
  businessLine?: string
}

const catalogTree = ref<CatalogNode[]>([])
const catalogOptions = ref<CatalogOption[]>([])
const productCatalogId = ref('')

/**
 * 展平目录树。返回完整字段（leafFlag / mappingComplete / 映射），
 * 供下拉选项过滤 + 选后映射回填使用。
 */
function flattenCatalogs(nodes: CatalogNode[], depth = 0): CatalogOption[] {
  const out: CatalogOption[] = []
  for (const node of nodes) {
    out.push({
      id: node.id,
      value: node.id,
      label: `${'　'.repeat(depth)}${node.catalogName}`,
      leafFlag: node.leafFlag,
      mappingComplete: node.mappingComplete,
      productTypeMapping: node.productTypeMapping,
      majorCategory: node.majorCategory,
      subCategory: node.subCategory,
      businessLine: node.businessLine,
    })
    if (node.children?.length) out.push(...flattenCatalogs(node.children, depth + 1))
  }
  return out
}

async function loadCatalogs() {
  try {
    const res = await catalogApi.tree({ productType: productType.value || undefined })
    catalogTree.value = res.data ?? []
    catalogOptions.value = flattenCatalogs(catalogTree.value).filter(
      (o) => o.leafFlag === 'TRUE' && o.mappingComplete,
    )
  } catch {
    catalogTree.value = []
    catalogOptions.value = []
  }
}

// productType 变化 → 重载目录 + 清空已选目录（避免残留非匹配项）
watch(productType, () => {
  if (!hydratingDraft) productCatalogId.value = ''
  void loadCatalogs()
})

/** 选择目录后，自动把映射信息写入只读字段（附件 2 §2.3.1） */
watch(productCatalogId, (id) => {
  if (!id) return
  const opt = catalogOptions.value.find((o) => o.id === id)
  if (!opt) return
  // 目录映射优先；映射为空时保留原值（可能是后端默认值）
  if (opt.productTypeMapping) formValues.productTypeMapping = opt.productTypeMapping
  if (opt.businessLine) formValues.businessLine = opt.businessLine
  if (opt.majorCategory) formValues.productCategory = opt.majorCategory
  // 产品类型以页面顶部「产品类型」为准，目录子类不覆盖用户选择
  if (productType.value) formValues.productType = productType.value
  if (effectiveCode.value) formValues.productCode = effectiveCode.value
})

/* ==================== 文档模板（前置选择） ==================== */
interface DocTemplateOption {
  id: string
  value: string
  label: string
}
const docTemplateOptions = ref<DocTemplateOption[]>([])
const docTemplateId = ref('')

/* ==================== 模板填充（v2.5.2 新增） ==================== */

/** 记录哪些字段被模板填充过，以及填充来源：
 *  - prefill：使用预填值填充（标签红）
 *  - default：使用默认值填充（标签紫）
 */
const templateMarks = reactive<Record<string, 'prefill' | 'default'>>({})

/** 应用模板前的表单快照：切换模板时先恢复，避免旧模板残留值 */
let templateSnapshot: Record<string, unknown> | null = null

/** 蛇形大写转驼峰：ADMISSION_REGION → admissionRegion */
function snakeToCamel(s: string): string {
  return s.toLowerCase().replace(/_([a-z])/g, (_, c: string) => c.toUpperCase())
}

/** 值是否算"有值"（供模板填充判断用） */
function hasTemplateValue(v: unknown, dataType: string): boolean {
  if (v == null) return false
  if (dataType === 'BOOL') return v !== ''
  if (Array.isArray(v)) return v.length > 0
  if (typeof v === 'string') return v.trim() !== ''
  return true
}

/** 把模板值规范化为 formValues 期望的形态（MultiSelect 用数组，其他用字符串） */
function normalizeTemplateValue(v: unknown, dataType: string): unknown {
  if (v == null) return undefined
  if (dataType === 'MULTI_ENUM') {
    if (Array.isArray(v)) return v.map(String)
    return String(v)
      .split(/[,，]/)
      .map((s) => s.trim())
      .filter(Boolean)
  }
  if (dataType === 'BOOL') {
    if (v === true) return 'TRUE'
    if (v === false) return 'FALSE'
    const s = String(v).toUpperCase()
    return s === 'TRUE' || s === 'FALSE' ? s : 'FALSE'
  }
  return String(v)
}

/** 清空模板填充标记，并把值回退到模板应用前的快照 */
function clearTemplateFill() {
  Object.keys(templateMarks).forEach((k) => delete templateMarks[k])
  if (templateSnapshot) {
    for (const [k, v] of Object.entries(templateSnapshot)) {
      formValues[k] = v
    }
    templateSnapshot = null
  }
}

/**
 * 解析并应用 templateConfig。
 *   - prefillValue 有值：
 *       原值有 → 覆盖，标记 overwritten（红）
 *       原值无 → 填入，标记 filled（紫）
 *   - prefillValue 无、defaultValue 有值：
 *       原值无 → 填入，标记 filled（紫）
 *       原值有 → 不覆盖、不标记
 *   - 都无 → 不动
 */
function applyTemplateConfig(rawConfig: string | undefined, _templateVersion?: string) {
  clearTemplateFill()

  if (!rawConfig) return

  let parsed: any
  try {
    parsed = JSON.parse(rawConfig)
  } catch {
    console.warn('[applyTemplateConfig] templateConfig 解析失败')
    return
  }

  const fields: any[] = Array.isArray(parsed?.fields) ? parsed.fields : []
  if (!fields.length) return

  // 快照：记录将被处理字段的旧值（用于切换/取消模板时恢复）
  const snapshot: Record<string, unknown> = {}
  for (const f of fields) {
    if (!f?.fieldCode) continue
    const key = snakeToCamel(f.fieldCode)
    if (key in formValues) snapshot[key] = formValues[key]
  }
  templateSnapshot = snapshot

  for (const f of fields) {
    if (!f?.fieldCode) continue
    const key = snakeToCamel(f.fieldCode)
    const dataType = String(f.dataType ?? '')
    const prefill = f.prefillValue
    const def = f.defaultValue
    const hadValue = !isEmptyValue(formValues[key])

    if (hasTemplateValue(prefill, dataType)) {
      // ✅ 预填值优先：无论原值有无，一律用预填值，标记 prefill（红）
      formValues[key] = normalizeTemplateValue(prefill, dataType)
      templateMarks[key] = 'prefill'
    } else if (hasTemplateValue(def, dataType) && !hadValue) {
      // ✅ 默认值：只在原值空时填入，标记 default（紫）
      formValues[key] = normalizeTemplateValue(def, dataType)
      templateMarks[key] = 'default'
    }
    // 其他情况：不覆盖、不标记
  }

  if (!formValues.templateSource || formValues.templateSource === '空白新建') {
    formValues.templateSource = '具体模板'
  }
  if (_templateVersion) {
    formValues.templateVersion = String(_templateVersion)
  }
}

/** 从下拉选项或 detail 接口取模板并应用 */
/**
 * 应用模板：只走 /v2/product-template-fields?productType=&templateId=，
 * 拿不到 templateConfig 时直接 toastError，不做 fallback。
 */
async function applyTemplateById(id: string) {
  if (!id) {
    clearTemplateFill()
    return
  }
  if (!productType.value) return

  try {
    const res = await v2Api.singleTemplateFields({
      productType: productType.value,
      templateId: id,
    })
    const raw = res.data as any
    if (raw?.templateConfig) {
      applyTemplateConfig(raw.templateConfig, raw.templateVersion)
    } else {
      console.warn('[applyTemplateById] 返回体无 templateConfig', raw)
      toastError('模板配置为空')
    }
  } catch (e) {
    console.error('[applyTemplateById] v2Api.singleTemplateFields 失败', e)
    toastError('加载模板配置失败')
  }
}

async function loadDocTemplates() {
  try {
    const mod: any = await import('@/modules/product-center/api/product-center').catch(() => null)
    if (!mod?.templateApi?.page) {
      docTemplateOptions.value = []
      return
    }
    const res = await mod.templateApi.page({
      pageNum: 1,
      pageSize: 100,
      status: 'PUBLISHED',
      deleteFlag: '0',
      productType: productType.value || '',
    })
    docTemplateOptions.value = (res.records ?? []).map((t: any) => {
      const id = String(t.id)
      return {
        id,
        value: id,
        label: t.templateName ?? t.docName ?? t.name ?? `模板 ${id}`,
      }
    })
  } catch {
    docTemplateOptions.value = []
  }
}

watch(docTemplateId, (id) => {
  if (!id) {
    clearTemplateFill()
    formValues.docTemplateScopeConfirm = ''
    return
  }
  const opt = docTemplateOptions.value.find((o) => o.id === id)
  formValues.docTemplateScopeConfirm = opt?.label ?? ''
  if (!formValues.docTemplateMatchMode) {
    formValues.docTemplateMatchMode = 'UPLOADED'
  }
  // 草稿回填时只恢复已选模板，不重新套用模板默认值（避免覆盖用户已保存的编辑）
  if (!hydratingDraft) void applyTemplateById(id)
})

/* ==================== 步骤：完全由后端 feature-config 决定 ==================== */
const steps = computed<StepConfig[]>(() => featureConfig.value?.steps ?? [])

/** StepBar 需要的数组格式 */
const stepBarSteps = computed(() =>
  steps.value.map((s, i) => ({
    key: s.stepKey ?? s.key ?? String(i),
    label: s.stepName ?? s.title ?? `步骤 ${i + 1}`,
  })),
)

/* ==================== 当前步骤对应的字段 ==================== */
const currentFields = computed<ProductFieldConfig[]>(
  () => steps.value[currentStep.value]?.fields ?? [],
)

/* ==================== 条件求值（visibleWhen / requiredWhen 前端镜像） ==================== */
function evalConditionGroup(g: ConditionGroup | undefined): boolean {
  if (!g) return true
  const results = g.conditions.map((c) => {
    if ('logic' in c && (c as ConditionGroup).conditions) {
      return evalConditionGroup(c as ConditionGroup)
    }
    const cond = c as Condition
    const v = formValues[cond.field]
    switch (cond.op) {
      case 'eq':
        return String(v ?? '') === String(cond.value ?? '')
      case 'ne':
        return String(v ?? '') !== String(cond.value ?? '')
      case 'in':
        return Array.isArray(cond.value) && cond.value.map(String).includes(String(v ?? ''))
      case 'notIn':
        return Array.isArray(cond.value) && !cond.value.map(String).includes(String(v ?? ''))
      case 'truthy':
        return !!v && v !== 'FALSE' && v !== 'false'
      case 'falsy':
        return !v || v === 'FALSE' || v === 'false'
      case 'gt':
        return Number(v ?? 0) > Number(cond.value ?? 0)
      case 'lt':
        return Number(v ?? 0) < Number(cond.value ?? 0)
      case 'contains':
        return String(v ?? '').includes(String(cond.value ?? ''))
      default:
        return true
    }
  })
  return g.logic === 'OR' ? results.some(Boolean) : results.every(Boolean)
}

/** 字段是否可见（visibleOnMode + visibleWhen） */
function isFieldVisible(f: ProductFieldConfig): boolean {
  if (f.visibleOnMode && !f.visibleOnMode.includes(mode)) return false
  if (f.visibleWhen && !evalConditionGroup(f.visibleWhen)) return false
  return true
}

/** 字段是否必填（required + visible + requiredWhen） */
function isFieldRequired(f: ProductFieldConfig): boolean {
  if (!isFieldVisible(f)) return false
  if (!f.required && !f.requiredWhen) return false
  if (f.requiredWhen) {
    // 有 requiredWhen：只在条件命中时必填
    return evalConditionGroup(f.requiredWhen)
  }
  return f.required === true
}

function isFieldEditable(f: ProductFieldConfig): boolean {
  if (f.type === 'readonly') return false            // 类型即只读
  if (f.readOnly === true) return false              // 永久只读
  if (mode === 'edit' && f.readOnlyOnUpdate === true) return false   // 仅更新时只读
  if (f.editableWhen && !evalConditionGroup(f.editableWhen)) return false
  if (f.disabledWhen && evalConditionGroup(f.disabledWhen)) return false
  return true
}


const currentFieldsWithRequired = computed<ProductFieldConfig[]>(() => {
  const marks = templateMarks
  return currentFields.value
    .filter((f) => isFieldVisible(f))
    .map((f) => ({
      ...f,
      required: isFieldRequired(f),
      disabled: !isFieldEditable(f),
      templateMark: marks[f.key],
    }))
})

/* ==================== 空值判断 ==================== */
function isEmptyValue(v: unknown): boolean {
  if (v == null) return true
  if (Array.isArray(v)) return v.length === 0
  if (typeof v === 'string') return v.trim() === ''
  return false
}

/* ==================== 步骤校验 ==================== */
function validateCurrentStep(): boolean {
  const newErrors: Record<string, string> = {}
  for (const f of currentFieldsWithRequired.value) {
    if (!f.required) continue
    const v = formValues[f.key]
    if (isEmptyValue(v)) {
      newErrors[f.key] = `${f.label}不能为空`
    }
  }
  // 清理当前步骤的旧错误（不误删其他步骤）
  for (const f of currentFields.value) {
    delete fieldErrors[f.key]
  }
  Object.assign(fieldErrors, newErrors)
  if (Object.keys(newErrors).length > 0) {
    toastError(`当前步骤有 ${Object.keys(newErrors).length} 项必填未完成`)
    return false
  }
  return true
}

/* ==================== 表单模式 ====================
 * 草稿续编仍按 create 模式渲染：草稿在正式提交前所有字段都可改，
 * 不套用 readOnlyOnUpdate（那是给“已创建产品”的更新场景准备的）。
 */
const mode: VisibleOnMode = 'create'

/* ==================== 初始化 ==================== */
async function loadFeatureConfig(pt: string) {
  if (!pt) {
    featureConfig.value = null
    return
  }
  configLoading.value = true
  configError.value = null
  try {
    const res = await productApi.featureConfig(pt)
    featureConfig.value = res.data ?? null
    initDefaultValues()
    // ✅ 已有草稿（编辑草稿 / 本页刚保存过草稿）：沿用库内原编码，不预占、不刷新
    if (hasDraft.value) {
      if (effectiveCode.value) formValues.productCode = effectiveCode.value
      return
    }
    // ✅ 首次预占（一次新建只占一次；已有预占时 reserve 内部直接复用，不重置倒计时）
    await nextCode.reserveExplicit()
    // ✅ 预占完成后回填产品代码
    if (productCode.value) formValues.productCode = productCode.value
  } catch (e) {
    configError.value = e as AppError
    featureConfig.value = null
  } finally {
    configLoading.value = false
  }
}

function initDefaultValues() {
  if (!featureConfig.value) return
  const allFields: ProductFieldConfig[] = [
    ...(featureConfig.value.steps ?? []).flatMap((s) => s.fields ?? []),
    ...(featureConfig.value.featureSets ?? []).flatMap((fs) => fs.fields ?? []),
  ]
  for (const f of allFields) {
    if (formValues[f.key] === undefined && f.defaultValue !== undefined) {
      formValues[f.key] = f.defaultValue
    }
  }
}

// ✅ 保险：templateVersion 在空白新建时显示「无」（即使后端 Schema 未配置 default）
watch(
  () => [formValues.templateSource, formValues.templateVersion] as const,
  ([source, version]) => {
    if (source === '空白新建' && !version) {
      formValues.templateVersion = '无'
    }
  },
  { immediate: true },
)
watch(
  () => currentFields.value.map((f) => `${f.key}:${isFieldVisible(f)}`).join('|'),
  () => {
    for (const f of currentFields.value) {
      if (!isFieldVisible(f) && f.onHideValue === 'clear' && f.key in formValues) {
        delete formValues[f.key]
      }
    }
  },
)

watch(productType, async (pt) => {
  if (!pt) return
  await Promise.all([
    loadFeatureConfig(pt),
    loadCatalogs(),
    loadDocTemplates(),
  ])
})

/** 上一次从 query 加载的 templateId（防止重复加载） */
let lastTemplateIdFromQuery = ''

/**
 * 从 route.query.templateId 加载模板。
 * 只在 templateId 变化时执行（首次进入 / 从其他页面带 query 进来时）。
 */
function syncTemplateFromQuery() {
  const templateId = (route.query.templateId as string) || ''
  if (!templateId) {
    lastTemplateIdFromQuery = ''
    return
  }
  if (templateId === lastTemplateIdFromQuery) return
  lastTemplateIdFromQuery = templateId
  void loadTemplateDefaults(templateId)
}

/** 逗号分隔字符串 → 数组;已是数组原样返回(幂等) */
function toArrayValue(v: unknown): string[] {
  if (v == null) return []
  if (Array.isArray(v)) return v.map(String).filter((s) => s !== '')
  const s = String(v).trim()
  if (!s) return []
  return s.split(/[,，]/).map((x) => x.trim()).filter(Boolean)
}

/** YYYYMMDD → YYYY-MM-DD;已是 YYYY-MM-DD 或空时原样返回(幂等) */
function toDisplayDate(v: unknown): string {
  if (v == null) return ''
  const s = String(v).trim()
  if (!s) return ''
  if (/^\d{8}$/.test(s)) {
    return `${s.slice(0, 4)}-${s.slice(4, 6)}-${s.slice(6, 8)}`
  }
  return s
}

/** YYYY-MM-DD → YYYYMMDD;已是 YYYYMMDD 或空时原样返回(幂等) */
function toApiDate(v: unknown): string | undefined {
  if (v == null) return undefined
  const s = String(v).trim()
  if (!s) return undefined
  if (/^\d{4}-\d{2}-\d{2}$/.test(s)) {
    return s.replace(/-/g, '')
  }
  return s
}

/** 多选/日期字段白名单:用于 loadDraftDetail 回填时按类型转换 */
const MULTI_SELECT_KEYS = new Set([
  'salesRegion', 'salesChannels', 'productTags', 'coDept',
  'admissionCustomerType', 'admissionCustomerSubtype',
  'admissionRegion', 'admissionChannel',
  'termTierRangeAdmission', 'noticeTermRange',
  'underlyingCategoryAdmission', 'agreementObjectSubtype',
  'disclosureDocTypes', 'attachmentGenStrategy', 'regulatoryReporting',
  'issueTarget', 'noticeChannels',
])

const DATE_KEYS = new Set([
  'establishDate', 'valueDate', 'maturityDate',
  'raiseStartDate', 'raiseEndDate', 'agreementSignDate',
])

/**
 * 编辑草稿：按 id 回填库内数据（原产品编码 + 已填字段），继续编辑直至正式提交。
 */
async function loadDraftDetail() {
  const id = productId.value
  if (!id) return
  // 本页刚保存生成的草稿：数据已在表单里，避免立刻回读造成步骤/模板状态闪回
  if (id === savedDraftId.value) return
  try {
    const res = await productApi.detail(id)
    const p = res.data as unknown as Record<string, unknown> | undefined
    if (!p) return

    draftCode.value = String(p.productCode ?? '')
    lastSavedAt.value = String(p.lastOperatedAt ?? p.updatedAt ?? '')
    // 切换到另一份草稿：先清空上一份的残留值，避免把 A 草稿的字段带到 B 草稿
    Object.keys(formValues).forEach((k) => delete formValues[k])
    Object.keys(fieldErrors).forEach((k) => delete fieldErrors[k])
    Object.keys(templateMarks).forEach((k) => delete templateMarks[k])
    templateSnapshot = null
    currentStep.value = 0

    // 只回填表单字段：排除系统 / 状态字段，避免污染提交体
    const skipKeys = new Set([
      'id', 'createTime', 'updateTime', 'createBy', 'updateBy', 'deleted', 'version',
      'productStatus', 'lifecycleStage', 'approvalStatus', 'channelStatus', 'blockingNode',
      'ownerOrgCode', 'ownerDeptCode', 'lastOperatedAt', 'productCode',
    ])
    hydratingDraft = true
    for (const [k, v] of Object.entries(p)) {
      if (v == null || skipKeys.has(k)) continue
      if (MULTI_SELECT_KEYS.has(k)) {
        // 多选:逗号字符串 → 数组(MultiSelect 要求 string[])
        formValues[k] = toArrayValue(v)
      } else if (DATE_KEYS.has(k)) {
        // 日期:YYYYMMDD → YYYY-MM-DD(原生 input[type=date] 要求带分隔符)
        formValues[k] = toDisplayDate(v)
      } else {
        formValues[k] = v
      }
    }
    formValues.productCode = draftCode.value
    productCatalogId.value = String(p.productCatalogId ?? '')
    docTemplateId.value = String(p.templateId ?? '')
    if (p.productType) productType.value = p.productType as ProductType

    // 等 productType / productCatalogId 相关 watch 执行完，再兜底回填一次
    await nextTick()
    hydratingDraft = false
    productCatalogId.value = String(p.productCatalogId ?? '')
    formValues.productCode = draftCode.value

    if (p.productStatus && p.productStatus !== 'DRAFT') {
      toastWarning('当前产品不是草稿状态，保存操作将不被允许')
    }
  } catch (e) {
    hydratingDraft = false
    toastError((e as { message?: string })?.message ?? '草稿加载失败，请返回列表重试')
  }
}

onMounted(() => {
  syncTemplateFromQuery()
  if (isEditMode.value) void loadDraftDetail()
})

// ✅ KeepAlive 恢复：只在预占确实已过期时刷新（不会每次回到页面都换号）
onActivated(() => {
  syncTemplateFromQuery()
  if (!hasDraft.value && codeReserved.value && nextCode.remainSeconds.value === 0) {
    void refreshCodeOnExpire()
  }
})

async function loadTemplateDefaults(id: string) {
  try {
    const res = await templateApi.detail(id)
    const tpl = res.data as any
    if (!tpl) return
    if (tpl.productType) productType.value = tpl.productType
    formValues.templateSource = '具体模板'
    formValues.templateVersion = tpl.templateVersion
      ? String(tpl.templateVersion)
      : tpl.version
        ? `V${tpl.version}`
        : '无'
    // ✅ 只设置 docTemplateId，watch 内部会自动调 applyTemplateById
    docTemplateId.value = String(tpl.id)
  } catch {
    // ignore
  }
}

/* ==================== 步骤切换 ==================== */
function onStepChange(index: number) {
  if (index < 0 || index >= steps.value.length) return
  // 向前跳转（点击已完成步骤）放行；向后跳转必须通过当前步骤校验
  if (index > currentStep.value && !validateCurrentStep()) return
  currentStep.value = index
}

function nextStep() {
  if (!validateCurrentStep()) return
  if (currentStep.value < steps.value.length - 1) currentStep.value++
}

function prevStep() {
  if (currentStep.value > 0) currentStep.value--
}

/* ==================== 提交 ==================== */
async function buildCreateReq(): Promise<ProductCreateReq | null> {
  if (!productType.value) {
    toastWarning('请选择产品类型')
    return null
  }
  if (!effectiveCode.value) {
    toastWarning('产品编码未生成，请重试')
    return null
  }
  const f = formValues

  const csv = (v: unknown): string | undefined => {
    if (v == null) return undefined
    if (Array.isArray(v)) {
      const s = v.map(String).filter((x) => x !== '').join(',')
      return s || undefined
    }
    const s = String(v).trim()
    return s || undefined
  }
  const str = (v: unknown): string | undefined => {
    if (v == null) return undefined
    const s = String(v).trim()
    return s || undefined
  }
  const bool = (v: unknown): 'TRUE' | 'FALSE' | undefined => {
    if (v === 'TRUE' || v === 'FALSE') return v
    if (v === true) return 'TRUE'
    if (v === false) return 'FALSE'
    return undefined
  }

  const req: ProductCreateReq = {
    /* ========== 标识 / 目录 / 系统 ========== */
    productCode: effectiveCode.value,
    productName: str(f.productName),
    productShortName: str(f.productShortName),
    productNameEn: str(f.productNameEn),
    productCategory: (f.productCategory as ProductCategory) || 'DEPOSIT',
    productType: productType.value,
    productCatalogId: productCatalogId.value || undefined,

    /* ========== 日期 / 期限 / 金额 ========== */
    establishDate: toApiDate(f.establishDate),
    valueDate: toApiDate(f.valueDate),
    maturityDate: toApiDate(f.maturityDate),
    termValue: str(f.termValue),
    termUnit: str(f.termUnit),
    currencyCode: str(f.currencyCode),
    minAmount: str(f.minAmount),
    incrementAmount: str(f.incrementAmount),
    maxAmount: str(f.maxAmount),
    salesRegion: csv(f.salesRegion),
    customerSegment: str(f.customerSegment),
    riskLevel: (f.riskLevel as RiskLevel) || undefined,
    isCapitalGuaranteed: bool(f.isCapitalGuaranteed),
    minRiskAssessLevel: str(f.minRiskAssessLevel),

    /* ========== v1.0.2 营销字段 ========== */
    summary: str(f.summary),
    detailText: str(f.detailText),
    heroImageUrl: str(f.heroImageUrl),
    isHot: bool(f.isHot),
    isRecommended: bool(f.isRecommended),

    /* ========== 流程字段 ========== */
    approvalFlowCode: str(f.approvalFlowCode),
    templateId: str(f.templateId),

    /* ========== Step 1 ========== */
    productDesc: str(f.productDesc),
    productTags: csv(f.productTags),
    coDept: csv(f.coDept),
    templateSource: str(f.templateSource),
    templateVersion: str(f.templateVersion),

    /* ========== Step 2 ========== */
    admissionCustomerType: csv(f.admissionCustomerType),
    admissionCustomerSubtype: csv(f.admissionCustomerSubtype),
    admissionRegion: csv(f.admissionRegion),
    admissionChannel: csv(f.admissionChannel),
    termTierRangeAdmission: csv(f.termTierRangeAdmission),
    noticeTermRange: csv(f.noticeTermRange),
    subscriptionThresholdCaliber: str(f.subscriptionThresholdCaliber),
    isTrueStructure: bool(f.isTrueStructure),
    underlyingCategoryAdmission: csv(f.underlyingCategoryAdmission),
    agreementObjectSubtype: csv(f.agreementObjectSubtype),
    involveForeignCurrency: bool(f.involveForeignCurrency),
    suitCurrency: str(f.suitCurrency),
    strategicPosition: str(f.strategicPosition),

    /* ========== Step 3 ========== */
    targetCustomerDesc: str(f.targetCustomerDesc),
    allowMinor: bool(f.allowMinor),
    allowForeignPerson: bool(f.allowForeignPerson),
    allowAgent: bool(f.allowAgent),
    suitabilityRule: str(f.suitabilityRule),
    setCoolingPeriod: bool(f.setCoolingPeriod),
    investorSuitabilityMatchRule: str(f.investorSuitabilityMatchRule),
    allowInstitution: bool(f.allowInstitution),
    invitationOnly: bool(f.invitationOnly),
    disclosureDocTypes: csv(f.disclosureDocTypes),

    /* ========== Step 4（manualDocTemplateId 已移除，改为顶部 docTemplateId 承载） ========== */
    quotaControl: bool(f.quotaControl),
    plannedIssueScale: str(f.plannedIssueScale),
    rollingIssue: bool(f.rollingIssue),
    rollingCycle: str(f.rollingCycle),
    multiTermIssue: bool(f.multiTermIssue),
    docTemplateMatchMode: docTemplateId.value ? 'UPLOADED' : str(f.docTemplateMatchMode),
    // ✅ 顶部选择文档模板后，用它承载后端 manualDocTemplateId 字段
    manualDocTemplateId: docTemplateId.value || undefined,
    docTemplateScopeConfirm: str(f.docTemplateScopeConfirm),
    attachmentGenStrategy: csv(f.attachmentGenStrategy),
    needExternalLegalOpinion: bool(f.needExternalLegalOpinion),
    needTestReport: bool(f.needTestReport),
    approvalRouteTemplate: str(f.approvalRouteTemplate),
    urgency: str(f.urgency),

    /* ========== Step 5 ========== */
    depositInsurance: str(f.depositInsurance),
    riskLevelPrelim: str(f.riskLevelPrelim),
    amlRiskLevel: str(f.amlRiskLevel),
    involveDerivative: bool(f.involveDerivative),
    crossBorderFx: bool(f.crossBorderFx),
    regulatoryReporting: csv(f.regulatoryReporting),
    complianceOpinionSummary: str(f.complianceOpinionSummary),
  }

  /* ========== v2.6 新建产品页字段（产品字段.md） ========== */
  Object.assign(req, {
    productSubType: str(f.productSubType),
    salesChannels: csv(f.salesChannels),
    forIndividual: bool(f.forIndividual),
    forInstitution: bool(f.forInstitution),
    raiseStartDate: toApiDate(f.raiseStartDate),
    raiseEndDate: toApiDate(f.raiseEndDate),
    isOpenEnded: bool(f.isOpenEnded),
    openFrequency: str(f.openFrequency),
    individualSingleLimit: str(f.individualSingleLimit),
    institutionSingleLimit: str(f.institutionSingleLimit),
    dailyLimit: str(f.dailyLimit),
    singleCustomerLimit: str(f.singleCustomerLimit),
    rateType: str(f.rateType),
    annualRate: str(f.annualRate),
    benchmarkRate: str(f.benchmarkRate),
    floatMethod: str(f.floatMethod),
    floatValue: str(f.floatValue),
    interestMethod: str(f.interestMethod),
    paymentMethod: str(f.paymentMethod),
    dayCountBasis: str(f.dayCountBasis),
    earlyWithdraw: bool(f.earlyWithdraw),
    earlyWithdrawInterestMethod: str(f.earlyWithdrawInterestMethod),
    agreedEarlyRate: str(f.agreedEarlyRate),
    canPledge: bool(f.canPledge),
    canTransfer: bool(f.canTransfer),
    autoRenew: bool(f.autoRenew),
    autoRenewTimes: str(f.autoRenewTimes),
    issueTarget: csv(f.issueTarget),
    certificateForm: str(f.certificateForm),
    individualStartAmount: str(f.individualStartAmount),
    institutionStartAmount: str(f.institutionStartAmount),
    transferPlatform: str(f.transferPlatform),
    linkedTargetType: str(f.linkedTargetType),
    targetDetail: str(f.targetDetail),
    returnType: str(f.returnType),
    minExpectedRate: str(f.minExpectedRate),
    maxExpectedRate: str(f.maxExpectedRate),
    hasKnockOut: bool(f.hasKnockOut),
    knockOutPrice: str(f.knockOutPrice),
    rateFloatRatio: str(f.rateFloatRatio),
    tieredInterest: bool(f.tieredInterest),
    interestCycle: str(f.interestCycle),
    accountType: str(f.accountType),
    allowOverdraft: bool(f.allowOverdraft),
    overdraftLimit: str(f.overdraftLimit),
    minRetainAmount: str(f.minRetainAmount),
    noticePeriod: str(f.noticePeriod),
    minWithdrawAmount: str(f.minWithdrawAmount),
    noticeChannels: csv(f.noticeChannels),
    autoTransferNotice: bool(f.autoTransferNotice),
    agreementNo: str(f.agreementNo),
    agreementType: str(f.agreementType),
    agreementSignDate: toApiDate(f.agreementSignDate),
    counterpartyName: str(f.counterpartyName),
    settlementMethod: str(f.settlementMethod),
    earlyWithdrawClause: str(f.earlyWithdrawClause),
  })

  return req
}

async function handleSaveDraft() {
  if (isCodeBlocked()) {
    toastWarning('产品编码刷新中，请稍后再保存')
    return
  }
  // 草稿必填：基础与分类信息（产品名称 + 产品类型）；其余模块按已填内容由后端门控校验
  if (!productType.value) {
    toastWarning('请先选择产品类型')
    return
  }
  if (isEmptyValue(formValues.productName)) {
    toastWarning('保存草稿前请先填写产品名称')
    return
  }
  const req = await buildCreateReq()
  if (!req) return
  try {
    await withSubmit(async () => {
      const draftId = currentDraftId.value
      if (draftId) {
        // 已有草稿（选用草稿带入或本页首次保存返回）：走更新，不新建、不换编码
        await productApi.updateDraft(draftId, req)
      } else {
        // 首次保存草稿：创建草稿；成功后记住 id 与编码，留在当前页继续编辑
        const created = await productApi.createDraft(req)
        savedDraftId.value = created.data.id
        draftCode.value = req.productCode ?? ''
        formValues.productCode = draftCode.value
        nextCode.reset() // 编码已落库，预占已由后端释放，停止倒计时
        void router.replace({ name: 'product-create', query: { id: created.data.id } })
      }
      lastSavedAt.value = new Date().toLocaleString('zh-CN')

      //清空全部数据


      toastSuccess('草稿已保存，可继续编辑或提交审批')
    })
  } catch (e) {
    await handleCodeConflictError(e)
  }
}

/** 统一处理编码相关错误：仅在预占确认失效时强制换号，其余原样抛出 */
async function handleCodeConflictError(e: unknown): Promise<void> {
  const err = e as { code?: string; message?: string }
  const code = err?.code ?? ''

  if (code === 'P01002' || code === 'P24002') {
    // 编码已被占用 / 预占失效：换一个新号，提示用户重新提交
    await nextCode.forceReserve()
    toastWarning('产品编码已刷新，请重新提交')
    return
  }
  if (code === 'P24001') {
    // 后端繁忙：提示手动重试，不自动刷新
    toastError('当前创建人数较多，编码生成繁忙，请稍后重试')
    return
  }
  // 其他错误：原样抛出，交给 withSubmit 处理
  throw e
}

/* ==================== 选用草稿 ==================== */

interface DraftOption {
  id: string
  productCode: string
  productName: string
  productType: string
  lastOperatedAt: string
}

const showDraftPicker = ref(false)
const draftPickerLoading = ref(false)
const draftOptions = ref<DraftOption[]>([])
const draftKeyword = ref('')

async function openDraftPicker() {
  showDraftPicker.value = true
  await loadDraftOptions()
}

async function loadDraftOptions() {
  draftPickerLoading.value = true
  try {
    const res = await productApi.draftPage({
      pageNum: 1,
      pageSize: 50,
      productName: draftKeyword.value.trim() || undefined,
    })
    draftOptions.value = (res.records ?? []).map((p) => ({
      id: String(p.id),
      productCode: p.productCode ?? '',
      productName: p.productName || '未命名草稿',
      productType: p.productType ?? '',
      lastOperatedAt: p.lastOperatedAt ?? p.updatedAt ?? '',
    }))
  } catch {
    draftOptions.value = []
    toastError('草稿列表加载失败')
  } finally {
    draftPickerLoading.value = false
  }
}

function productTypeLabel(code: string): string {
  return labelOfByDict('PRODUCT_TYPE', code) || code || '—'
}

/** 选用草稿：切到 product-create?id=xxx，由路由 watch 触发回填 */
function chooseDraft(id: string) {
  showDraftPicker.value = false
  if (id === productId.value) return
  router.push({ name: 'product-create', query: { id } })
}

/** 新建空白：清掉草稿身份，重新占用新的产品编码 */
function startBlank() {
  showDraftPicker.value = false
  router.push({ name: 'product-create' })
}

const showConfirmDialog = ref(false)

async function handleSubmitApproval() {
  // 必填 / 格式 / 业务规则统一由后端在正式提交时校验（draft=false），前端只做确认

  // ✅ 预加载字典（确认弹窗里预览需要 code→label）
  const dictCodes = collectVisibleDictCodes()
  if (dictCodes.length) void preloadDicts(dictCodes)

  showConfirmDialog.value = true
}

/** 收集所有可见字段的 dictCode（去重） */
function collectVisibleDictCodes(): string[] {
  const codes = new Set<string>()
  for (const step of steps.value) {
    for (const f of step.fields ?? []) {
      if (!isFieldVisible(f)) continue
      if (f.dictCode) codes.add(f.dictCode)
    }
  }
  return Array.from(codes)
}

/** 弹窗内点「确认提交」后真正调后端 */
async function doSubmitApproval() {
  const flow = await ensureCreateApprovalFlowConfigured()
  if (!flow) return
  if (isCodeBlocked()) {
    toastWarning('产品编码刷新中，请稍后再提交')
    return
  }

  const req = await buildCreateReq()
  if (!req) return

  try {
    await withSubmit(async () => {
      let draftId = currentDraftId.value
      if (draftId) {
        await productApi.updateDraft(draftId, req)
      } else {
        const created = await productApi.createDraft(req)
        draftId = created.data.id
        savedDraftId.value = draftId
        draftCode.value = req.productCode ?? ''
        formValues.productCode = draftCode.value
        nextCode.reset()
        void router.replace({ name: 'product-create', query: { id: draftId } })
      }

      const res = await productApi.submitApproval(draftId, {
        product: req,
        flowId: flow.id,
      })
      const instanceCode = res?.data?.instanceCode
      showConfirmDialog.value = false
      toastSuccess(instanceCode ? `已提交审批，审批单号 ${instanceCode}` : '已提交审批')
      router.push({ name: 'product-list' })
    })
  } catch (e) {
    const code = (e as { code?: string })?.code ?? ''
    if (code === 'P01002' || code === 'P24001' || code === 'P24002') {
      await handleCodeConflictError(e)
    }
  }
}

/** 「新建产品」审批流程配置校验：必须存在启用中的 PRODUCT 审批流 */
async function ensureCreateApprovalFlowConfigured(): Promise<ApprovalFlow | null> {
  try {
    const res = await approvalFlowApi.enabled('PRODUCT')
    const flow = (res?.data ?? null) as ApprovalFlow | null
    if (flow && flow.status === 'ACTIVE') return flow
    toastWarning('暂未配置启用中的「研发准入」审批流，请先在审批中心配置')
    return null
  } catch {
    toastWarning('审批流配置校验失败，请稍后重试')
    return null
  }
}

/** 当前 step 下可见的字段（弹窗预览用） */
function visibleFieldsOfStep(step: StepConfig): ProductFieldConfig[] {
  return (step.fields ?? []).filter((f) => isFieldVisible(f))
}

/**
 * 预览值格式化：
 *  - 有 dictCode 时，把 code 转成 label（如 `INDIVIDUAL` → `个人客户`）
 *  - 数组用顿号连接（每个元素独立转换）
 *  - TRUE/FALSE → 是/否
 *  - 空 → 无
 */
function formatPreviewValue(v: unknown, field: ProductFieldConfig): string {
  if (v == null || v === '') return '无'
  const dictCode = field.dictCode

  const toLabel = (val: string): string => {
    if (!dictCode) return val
    return labelOfByDict(dictCode, val) || val
  }

  if (Array.isArray(v)) {
    if (v.length === 0) return '无'
    return v.map(String).map(toLabel).join('、')
  }
  if (typeof v === 'boolean') return v ? '是' : '否'
  const s = String(v)
  if (s === 'TRUE') return '是'
  if (s === 'FALSE') return '否'
  return toLabel(s) || '无'
}

function handleCancel() {
  nextCode.reset()
  resetAll()
  lastTemplateIdFromQuery = ''
  router.back()
}
</script>

<template>
  <div class="au-page create-view">
    <header class="au-page-header">
      <nav class="au-breadcrumb">
        <a class="au-breadcrumb-link" @click="router.push({ name: 'product-board' })">产品中心</a>
        <span class="au-breadcrumb-sep">›</span>
        <span class="au-breadcrumb-current">{{ hasDraft ? '编辑草稿' : '新建产品' }}</span>
      </nav>
      <div class="au-actions">
        <button v-if="isEditMode" class="au-btn-ghost" type="button" @click="startBlank">新建空白</button>
        <button class="au-btn-ghost" type="button" @click="handleCancel">取消</button>
        <button class="au-btn-ghost" type="button" @click="openDraftPicker">选用草稿</button>
        <button class="au-btn-ghost" type="button" :disabled="submitting" @click="handleSaveDraft">
          保存草稿
        </button>
        <button class="au-btn-primary" type="button" :disabled="submitting" @click="handleSubmitApproval">
          {{ submitting ? '提交中…' : '提交审批' }}
        </button>
      </div>
    </header>

    <!-- 步骤条：直接渲染 featureConfig.steps（不依赖 wizard 状态） -->
    <WizardSteps :steps="displaySteps" :current="currentStep"
      :clickable="featureConfig !== null && stepBarSteps.length > 0" class="create-wizard" @change="onStepChange" />

    <!-- 草稿最近保存时间 -->
    <div v-if="lastSavedAt" class="wizard-hint">
      草稿最近保存：{{ lastSavedAt }}
    </div>

    <!-- Guard 错误 -->
    <GuardErrorAlert v-if="guardErrors.length" :errors="guardErrors" title="动作前置条件未满足" class="create-wizard" />

    <!-- 顶部选择区：产品类型 / 产品目录 / 文档模板 -->
    <section class="type-picker">
      <label class="type-picker__label">产品类型</label>
      <DictSelect class="type-picker__dict" dict-code="PRODUCT_TYPE" :model-value="productType"
        @update:model-value="onProductTypeChange" />

      <!-- 产品目录：需要 productType，disabled 兜底 -->
      <label class="type-picker__label">产品目录</label>
      <ClearableSelect v-model="productCatalogId" :options="catalogOptions" :disabled="!productType" width="280px" />

      <!-- 产品模板：productType 有值才显示 -->
      <label class="type-picker__label">产品模板</label>
      <ClearableSelect v-model="docTemplateId" :options="docTemplateOptions" :disabled="!productType" width="240px" />

      <!-- 已有草稿（路由带入 / 本页刚保存）：展示库内原编码，不预占、不倒计时 -->
      <div v-if="hasDraft && draftCode" class="type-picker__code">
        <div class="code-chip">
          <span class="code-chip__label">产品编码</span>
          <b class="code-chip__value">{{ draftCode }}</b>
          <span class="type-picker__code-tag">草稿</span>
        </div>
      </div>

      <!-- 预占编码 + 有效期倒计时：手动刷新 / 到期自动刷新；切换产品类型不会重置 -->
      <div v-else-if="productCode" class="type-picker__code">
        <div class="code-chip">
          <span class="code-chip__label">预占编码</span>
          <b class="code-chip__value">{{ productCode }}</b>
          <span v-if="codeReserved" class="type-picker__code-tag">已预占</span>
        </div>

        <Countdown :total="aliveTimes" :active="codeReserved && !refreshingCode" :warn-at="15"
          @expire="refreshCodeOnExpire" @refresh="refreshCodeOnExpire" />
      </div>
    </section>

    <Loading v-if="configLoading" text="加载字段配置…" />
    <ErrorState v-else-if="configError" :error="configError" @retry="productType && loadFeatureConfig(productType)" />
    <div v-else-if="!productType" class="empty-hint">
      请先选择产品类型，然后配置产品信息
    </div>

    <template v-else-if="featureConfig">
      <div v-if="currentFieldsWithRequired.length === 0" class="step-empty">
        该步骤暂无主表字段，可稍后在【产品信息补充】页进行详细补录。
      </div>

      <SchemaForm :feature-sets="schemaFeatureSets" :model-value="formValues" :mode="mode" :errors="fieldErrors"
        :rules-by-code="rulesByCode" @update:model-value="(v) => Object.assign(formValues, v)"
        @field-clear="(k) => delete formValues[k]" />

      <footer class="create-footer">
        <button class="au-btn-ghost" type="button" :disabled="currentStep === 0" @click="prevStep">
          上一步
        </button>
        <button v-if="currentStep < steps.length - 1" class="au-btn-primary" type="button" @click="nextStep">
          下一步
        </button>
        <button v-else class="au-btn-primary" type="button" :disabled="submitting" @click="handleSubmitApproval">
          {{ submitting ? '提交中…' : '提交审批' }}
        </button>
      </footer>
    </template>

    <!-- 提交审批：审批单预览 + 审批流程配置挡板 -->
    <Modal v-model:open="showConfirmDialog" title="审批单预览" width="880px">
      <div class="confirm-preview">
        <!-- 摘要信息 -->
        <div class="confirm-preview__summary">
          <div>
            <span class="confirm-preview__summary-label">产品代码</span>
            <span class="confirm-preview__summary-value">{{ effectiveCode || '—' }}</span>
          </div>
          <div>
            <span class="confirm-preview__summary-label">产品名称</span>
            <span class="confirm-preview__summary-value">{{ formValues.productName || '—' }}</span>
          </div>
          <div>
            <span class="confirm-preview__summary-label">产品类型</span>
            <span class="confirm-preview__summary-value">{{ productType || '—' }}</span>
          </div>
        </div>

        <!-- 按步骤分组展示字段 -->
        <div v-for="step in steps" :key="step.stepKey" class="confirm-preview__section">
          <h4 class="confirm-preview__section-title">
            {{ step.stepName }}
          </h4>
          <div class="confirm-preview__grid">
            <div v-for="f in visibleFieldsOfStep(step)" :key="f.key" class="confirm-preview__item">
              <span class="confirm-preview__label" :class="{
                'is-prefill': templateMarks[f.key] === 'prefill',
                'is-default': templateMarks[f.key] === 'default',
              }">
                {{ f.label }}
              </span>
              <span class="confirm-preview__value">{{ formatPreviewValue(formValues[f.key], f) }}</span>
            </div>
          </div>
        </div>
      </div>

      <template #footer>
        <button class="au-btn-ghost" type="button" @click="showConfirmDialog = false">取消</button>
        <button class="au-btn-primary" type="button" :disabled="submitting" @click="doSubmitApproval">
          {{ submitting ? '提交中…' : '确认提交' }}
        </button>
      </template>
    </Modal>

    <!-- 选用草稿：列出草稿箱中的草稿，选中后按原编码继续编辑 -->
    <Modal v-model:open="showDraftPicker" title="选用草稿" width="760px">
      <div class="draft-picker">
        <form class="draft-picker__search" @submit.prevent="loadDraftOptions">
          <input v-model="draftKeyword" class="draft-picker__input" type="text" placeholder="按产品名称搜索草稿"
            autocomplete="off" />
          <button class="au-btn-primary" type="submit">搜索</button>
          <button class="au-btn-ghost" type="button" @click="startBlank">新建空白</button>
        </form>

        <Loading v-if="draftPickerLoading" text="加载草稿…" />
        <div v-else-if="draftOptions.length === 0" class="draft-picker__empty">
          暂无草稿，填写产品名称与产品类型后点击「保存草稿」即可生成
        </div>
        <ul v-else class="draft-picker__list">
          <li v-for="d in draftOptions" :key="d.id" class="draft-picker__item">
            <div class="draft-picker__main">
              <div class="draft-picker__name">{{ d.productName }}</div>
              <div class="draft-picker__meta">
                <span>{{ d.productCode }}</span>
                <span>{{ productTypeLabel(d.productType) }}</span>
                <span v-if="d.lastOperatedAt">最近保存 {{ d.lastOperatedAt }}</span>
              </div>
            </div>
            <button class="au-btn-ghost" type="button" @click="chooseDraft(d.id)">继续编辑</button>
          </li>
        </ul>
      </div>
    </Modal>

  </div>



</template>

<style scoped>
.step-empty {
  padding: 60px 20px;
  text-align: center;
  font-size: 13px;
  color: var(--text-tertiary, #8a8699);
  background: var(--bg-subtle, rgba(124, 92, 220, 0.03));
  border-radius: var(--radius-panel, 6px);
  margin-bottom: 24px;
}

.create-view {
  padding: 32px 36px 48px;
  max-width: 1200px;
}

.create-wizard {
  margin-bottom: 16px;
}

.wizard-hint {
  padding: 12px 16px;
  margin-bottom: 16px;
  font-size: 12px;
  color: var(--text-tertiary, #8a8699);
  background: var(--bg-subtle, rgba(124, 92, 220, 0.03));
  border-radius: var(--radius-panel, 6px);
}

.type-picker {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px 20px;
  margin-bottom: 24px;
  background: var(--bg-panel, #fff);
  border: 1px solid var(--border, rgba(124, 92, 220, 0.16));
  border-radius: var(--radius-panel, 6px);
  flex-wrap: wrap;
}

.type-picker__label {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-secondary, #5a5a7a);
}

.type-picker__select {
  height: 34px;
  min-width: 200px;
  max-width: 280px;
  padding: 0 12px;
  font-size: 13px;
  color: var(--text-primary, #23202e);
  background: var(--bg-panel, #fff);
  border: 1px solid var(--border, rgba(124, 92, 220, 0.16));
  border-radius: var(--radius-input, 7px);
  outline: none;
  font-family: inherit;
  cursor: pointer;
}

.type-picker__select:disabled {
  background: var(--bg-subtle, rgba(124, 92, 220, 0.04));
  cursor: not-allowed;
}

.type-picker__select:focus {
  border-color: var(--primary, #6c5ce7);
  box-shadow: 0 0 0 3px var(--primary-ring, rgba(108, 92, 231, 0.12));
}

.type-picker__code {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 14px;
  padding-left: 16px;
  border-left: 1px dashed var(--border, rgba(124, 92, 220, 0.16));
}

.code-chip {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: var(--text-secondary, #5a5a7a);
  font-variant-numeric: tabular-nums;
}

.code-chip__label {
  color: var(--text-tertiary, #8a8699);
}

.code-chip__value {
  color: var(--primary, #6c5ce7);
  font-weight: 600;
  letter-spacing: 0.3px;
}

/* 窄屏时顶部选择条会 wrap，此时去掉分隔线、整行两端对齐 */
@media (max-width: 1180px) {
  .type-picker__code {
    width: 100%;
    margin-left: 0;
    padding-left: 0;
    border-left: none;
    justify-content: space-between;
  }
}

.type-picker__code-tag {
  margin-left: 6px;
  padding: 2px 6px;
  font-size: 10px;
  background: var(--success-soft, #e8f5ef);
  color: var(--success, #239b75);
  border-radius: 4px;
}

.empty-hint {
  padding: 60px 20px;
  text-align: center;
  font-size: 13px;
  color: var(--text-tertiary, #8a8699);
  background: var(--bg-subtle, rgba(124, 92, 220, 0.03));
  border-radius: var(--radius-panel, 6px);
}

.create-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 24px;
  padding-top: 16px;
  border-top: 1px solid var(--border, rgba(124, 92, 220, 0.12));
}

/* ==================== 提交审批确认弹窗 ==================== */
.confirm-preview {
  display: flex;
  flex-direction: column;
  gap: 20px;
  max-height: 65vh;
  overflow-y: auto;
  padding-right: 4px;
}

.confirm-preview__summary {
  display: flex;
  flex-wrap: wrap;
  gap: 24px;
  padding: 14px 16px;
  background: var(--bg-subtle, rgba(124, 92, 220, 0.03));
  border: 1px solid var(--border, rgba(124, 92, 220, 0.12));
  border-radius: 8px;
}

.confirm-preview__summary>div {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 160px;
}

.confirm-preview__summary-label {
  font-size: 11px;
  color: var(--text-tertiary, #8a8699);
}

.confirm-preview__summary-value {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary, #23202e);
}

.confirm-preview__section {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.confirm-preview__section-title {
  margin: 0;
  padding-bottom: 8px;
  font-size: 13px;
  font-weight: 700;
  color: var(--text-primary, #23202e);
  border-bottom: 1px solid var(--border, rgba(124, 92, 220, 0.12));
}

.confirm-preview__grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px 24px;
}

.confirm-preview__item {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  min-width: 0;
  padding: 4px 0;
  border-bottom: 1px dashed rgba(124, 92, 220, 0.08);
}

.confirm-preview__label {
  flex-shrink: 0;
  min-width: 110px;
  font-size: 12px;
  color: var(--text-secondary, #5f5b70);
  line-height: 1.5;
}

.confirm-preview__label.is-prefill {
  color: #dc2626;
  font-weight: 600;
}

.confirm-preview__label.is-default {
  color: #5b21b6;
  font-weight: 600;
}

.confirm-preview__value {
  flex: 1;
  min-width: 0;
  font-size: 13px;
  color: var(--text-primary, #23202e);
  word-break: break-word;
  line-height: 1.5;
}

@media (max-width: 640px) {
  .confirm-preview__grid {
    grid-template-columns: 1fr;
  }

  .confirm-preview__summary {
    flex-direction: column;
    gap: 12px;
  }
}

/* ==================== 选用草稿 ==================== */
.draft-picker {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.draft-picker__search {
  display: flex;
  gap: 8px;
  align-items: center;
}

.draft-picker__input {
  flex: 1;
  height: 34px;
  padding: 0 12px;
  font-size: 13px;
  color: var(--text-primary, #23202e);
  background: var(--bg-panel, #fff);
  border: 1px solid var(--border, rgba(124, 92, 220, 0.16));
  border-radius: var(--radius-input, 7px);
  outline: none;
  font-family: inherit;
}

.draft-picker__input:focus {
  border-color: var(--primary, #6c5ce7);
  box-shadow: 0 0 0 3px var(--primary-ring, rgba(108, 92, 231, 0.12));
}

.draft-picker__empty {
  padding: 40px 16px;
  text-align: center;
  font-size: 12.5px;
  color: var(--text-tertiary, #8a8699);
  background: var(--bg-subtle, rgba(124, 92, 220, 0.03));
  border-radius: 8px;
}

.draft-picker__list {
  margin: 0;
  padding: 0;
  list-style: none;
  max-height: 52vh;
  overflow-y: auto;
}

.draft-picker__item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 12px 4px;
  border-bottom: 1px dashed var(--border, rgba(124, 92, 220, 0.12));
}

.draft-picker__item:last-child {
  border-bottom: none;
}

.draft-picker__main {
  min-width: 0;
}

.draft-picker__name {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary, #23202e);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.draft-picker__meta {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 4px;
  font-size: 11.5px;
  color: var(--text-tertiary, #8a8699);
  font-variant-numeric: tabular-nums;
}
</style>
