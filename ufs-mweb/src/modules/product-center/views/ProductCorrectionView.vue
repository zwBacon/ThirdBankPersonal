<script setup lang="ts">
// ============================================================
// ProductCorrectionView.vue · 发行前信息更正
// 契约：《产品中心改造最终清单》§3 动作 9 `initiate-correction`
//   payload: { reason, changes{} }
// 约束：
//   · 不做阶段判断，入口与可用性全部来自 state.allowedActions
//   · 身份字段在参数页只读，更正统一走本页 + 审批
//   · 阻断原因只展示 state.blockingReasons / guardErrors
// ============================================================
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { productApi } from '@/modules/product-center/api/product-center'
import { catalogApi } from '@/modules/product-center/api/catalog'
import { useProductState } from '@/modules/product-center/composables/useProductState'
import { useProductAction } from '@/modules/product-center/composables/useProductAction'
import { useDict } from '@/composables/useDict'
import type { CatalogNode } from '@/modules/product-center/types/catalog'
import type { AllowedAction } from '@/modules/product-center/types/v2'
import type { Product } from '@/modules/product-center/types/product'
import DictSelect from '@/components/DictSelect.vue'
import FormItem from '@/components/FormItem.vue'
import Loading from '@/components/Loading.vue'
import EmptyState from '@/components/EmptyState.vue'
import GuardErrorAlert from '@/modules/product-center/components/GuardErrorAlert.vue'
import { ROUTE_NAMES } from '@/utils/constants'

const route = useRoute()
const router = useRouter()
const productId = computed(() => String(route.params.id ?? ''))

const { state, actions, blockingReasons, loading: stateLoading, error: stateError, reload } =
  useProductState(productId)
const { submitting, guardErrors, run } = useProductAction()

const productTypeDict = useDict('PRODUCT_TYPE')

/** 更正动作：只从 allowedActions 取，不判断阶段 */
const correctionAction = computed<AllowedAction | undefined>(() =>
  actions.value.find((a) => a.code === 'initiate-correction'),
)

/* ==================== 基线：产品身份字段 ==================== */
const basic = ref<Product | null>(null)
const basicLoading = ref(false)

const form = reactive({
  productName: '',
  productShortName: '',
  productType: '',
  catalogNodeId: '',
  businessLine: '',
  reason: '',
})

const baseline = reactive({
  productName: '',
  productShortName: '',
  productType: '',
  catalogNodeId: '',
  businessLine: '',
})

async function loadBasic() {
  if (!productId.value) return
  basicLoading.value = true
  try {
    const res = await productApi.fullDetail(productId.value)
    basic.value = res.data?.basic ?? null
    baseline.productName = basic.value?.productName ?? ''
    baseline.productShortName = basic.value?.productShortName ?? ''
    form.productName = baseline.productName
    form.productShortName = baseline.productShortName
  } catch {
    basic.value = null
  } finally {
    basicLoading.value = false
  }
}

/** 类型 / 目录 / 条线基线取自 state（身份字段唯一真源） */
watch(
  state,
  (s) => {
    if (!s) return
    baseline.productType = s.productTypeSnapshot ?? ''
    baseline.catalogNodeId = s.catalogNodeId ?? ''
    baseline.businessLine = s.businessLine ?? ''
    form.productType = baseline.productType
    form.catalogNodeId = baseline.catalogNodeId
    form.businessLine = baseline.businessLine
  },
  { immediate: true },
)

/* ==================== 目录树 ==================== */
const catalogOptions = ref<Array<{ id: string; label: string }>>([])

function flattenCatalogs(nodes: CatalogNode[], depth = 0): Array<{ id: string; label: string }> {
  const out: Array<{ id: string; label: string }> = []
  for (const node of nodes) {
    out.push({ id: node.id, label: `${'　'.repeat(depth)}${node.catalogName}` })
    if (node.children?.length) out.push(...flattenCatalogs(node.children, depth + 1))
  }
  return out
}

async function loadCatalogs() {
  try {
    const res = await catalogApi.tree()
    catalogOptions.value = flattenCatalogs(res.data ?? [])
  } catch {
    catalogOptions.value = []
  }
}

/* ==================== 变更差异 ==================== */
const changes = computed<Record<string, string>>(() => {
  const diff: Record<string, string> = {}
  if (form.productName !== baseline.productName) diff.productName = form.productName.trim()
  if (form.productShortName !== baseline.productShortName)
    diff.productShortName = form.productShortName.trim()
  if (form.productType !== baseline.productType) diff.productType = form.productType
  if (form.catalogNodeId !== baseline.catalogNodeId) diff.catalogNodeId = form.catalogNodeId
  if (form.businessLine !== baseline.businessLine) diff.businessLine = form.businessLine
  return diff
})

const changedCount = computed(() => Object.keys(changes.value).length)
const reasonValid = computed(() => form.reason.trim().length > 0)
const canSubmit = computed(
  () => !!correctionAction.value?.enabled && changedCount.value > 0 && reasonValid.value,
)

/* ==================== 提交 ==================== */
const submittedInstance = ref('')

async function handleSubmit() {
  const action = correctionAction.value
  if (!action) return
  const res = await run(productId.value, action, {
    expectedVersion: state.value?.version,
    reason: form.reason.trim(),
    params: { reason: form.reason.trim(), changes: changes.value },
    confirmText: `确认提交发行前信息更正（${changedCount.value} 项）？提交后进入审批。`,
  })
  if (!res.ok) return
  submittedInstance.value = res.response?.approvalInstance?.instanceCode ?? ''
  await reload()
  await loadBasic()
}

/* ==================== 返回 ==================== */
function goDetail() {
  router.push({ name: ROUTE_NAMES.PRODUCT_DETAIL, params: { id: productId.value } })
}

onMounted(() => {
  void loadBasic()
  void loadCatalogs()
})

// 供模板使用：字典文案
const typeLabel = computed(() => productTypeDict.labelOf(baseline.productType) || baseline.productType)
</script>

<template>
  <div class="au-page correction-view">
    <header class="au-page-header">
      <nav class="au-breadcrumb">
        <a class="au-breadcrumb-link" @click="goDetail">产品详情</a>
        <span class="au-breadcrumb-sep">›</span>
        <span class="au-breadcrumb-current">发行前信息更正</span>
      </nav>
      <div class="au-actions">
        <button class="au-btn-ghost" type="button" @click="goDetail">返回详情</button>
      </div>
    </header>

    <p class="rule-note">
      产品的<b>名称 / 简称 / 类型 / 目录 / 条线</b>属于身份字段，参数页只读；
      发行前发现填写错误时，统一通过本页发起更正，更正需经审批后生效。
    </p>

    <Loading v-if="stateLoading || basicLoading" text="加载产品状态…" />
    <EmptyState v-else-if="stateError" title="状态加载失败" :description="stateError.message" />
    <EmptyState v-else-if="!state" title="产品不存在或无权访问" />

    <template v-else>
      <!-- 块 1：当前状态与动作可用性 -->
      <section class="correction-section">
        <div class="correction-section__head">
          <h3 class="correction-section__title">当前状态</h3>
          <span class="correction-section__code">{{ state.productCode }}</span>
        </div>
        <div class="correction-kv">
          <span class="correction-kv__label">当前产品名称</span>
          <span class="correction-kv__value">{{ baseline.productName || '—' }}</span>
          <span class="correction-kv__label">产品类型</span>
          <span class="correction-kv__value">{{ typeLabel || '—' }}</span>
        </div>
        <GuardErrorAlert
          v-if="blockingReasons.length"
          :errors="blockingReasons"
          title="当前阻断原因（来自后端）"
        />
        <p v-if="!correctionAction" class="correction-hint">
          当前产品未下发「发行前信息更正」动作，暂不可发起。
        </p>
        <p v-else-if="!correctionAction.enabled" class="correction-hint">
          {{ correctionAction.message || correctionAction.reasonCode || '当前不可发起更正' }}
        </p>
      </section>

      <!-- 块 2：身份字段更正 -->
      <section class="correction-section">
        <div class="correction-section__head">
          <h3 class="correction-section__title">身份字段更正</h3>
          <span class="correction-section__code">仅提交有变化的字段（{{ changedCount }} 项）</span>
        </div>

        <div class="correction-form">
          <FormItem label="产品名称" required :hint="`原值：${baseline.productName || '—'}`">
            <input v-model="form.productName" class="correction-input" type="text" maxlength="100" />
          </FormItem>

          <FormItem label="产品简称" :hint="`原值：${baseline.productShortName || '—'}`">
            <input v-model="form.productShortName" class="correction-input" type="text" maxlength="50" />
          </FormItem>

          <FormItem label="产品类型" required>
            <DictSelect v-model="form.productType" dict-code="PRODUCT_TYPE" />
          </FormItem>

          <FormItem label="产品目录" required>
            <select v-model="form.catalogNodeId" class="correction-input">
              <option value="">请选择目录</option>
              <option v-for="c in catalogOptions" :key="c.id" :value="c.id">{{ c.label }}</option>
            </select>
          </FormItem>

          <FormItem label="业务条线">
            <DictSelect v-model="form.businessLine" dict-code="BUSINESS_LINE" />
          </FormItem>
        </div>

        <FormItem label="更正原因" required hint="请说明更正背景与影响范围，审批人将据此判断">
          <textarea v-model="form.reason" class="correction-textarea" rows="4" maxlength="500" />
        </FormItem>

        <GuardErrorAlert
          v-if="guardErrors.length"
          :errors="guardErrors"
          title="动作前置条件未满足"
        />

        <div class="correction-footer">
          <button
            class="au-btn-primary"
            type="button"
            :disabled="!canSubmit || submitting"
            @click="handleSubmit"
          >
            {{ submitting ? '提交中…' : '发起更正' }}
          </button>
          <span v-if="changedCount === 0" class="correction-hint">尚未修改任何字段</span>
          <span v-else-if="!reasonValid" class="correction-hint">请填写更正原因</span>
        </div>

        <p v-if="submittedInstance" class="correction-success">
          已提交审批：{{ submittedInstance }}
        </p>
      </section>
    </template>
  </div>
</template>

<style scoped>
.correction-view {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.rule-note {
  margin: 0;
  padding: 8px 12px;
  background: var(--bg-subtle, #f7f8fa);
  border-radius: 4px;
  color: var(--text-secondary);
  font-size: 13px;
}

.correction-section {
  background: var(--bg-surface);
  border: 1px solid var(--border);
  border-radius: 6px;
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.correction-section__head {
  display: flex;
  align-items: baseline;
  gap: 12px;
}

.correction-section__title {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
}

.correction-section__code {
  color: var(--text-tertiary);
  font-size: 12px;
}

.correction-kv {
  display: grid;
  grid-template-columns: 120px 1fr 120px 1fr;
  gap: 8px 12px;
  font-size: 13px;
}

.correction-kv__label {
  color: var(--text-tertiary);
}

.correction-form {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 24px;
}

.correction-input,
.correction-textarea {
  width: 100%;
  box-sizing: border-box;
  padding: 6px 8px;
  border: 1px solid var(--border);
  border-radius: 4px;
  background: var(--bg-surface);
  color: var(--text-primary);
  font-size: 13px;
}

.correction-textarea {
  resize: vertical;
}

.correction-footer {
  display: flex;
  align-items: center;
  gap: 12px;
}

.correction-hint {
  color: var(--text-tertiary);
  font-size: 12px;
  margin: 0;
}

.correction-success {
  color: var(--success, #52c41a);
  font-size: 13px;
  margin: 0;
}
</style>
