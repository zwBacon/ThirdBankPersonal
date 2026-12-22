<script setup lang="ts">
// ============================================================
// ProductStateCell.vue · 三维状态展示（生命周期 / 审批 / 上下架+销售+渠道）
// 契约：GET /v2/products/{id}/state 或 POST /v2/products/state-batch
// 约束：标签走 labelOf、颜色走 themeOf（字典 item_extra.theme），组件内无状态字面量
// ============================================================
import { computed } from 'vue'
import StatusTag from '@/components/aurum/StatusTag.vue'
import { useDict } from '@/composables/useDict'
import type { AllowedAction, ProductState, ProductStateLite } from '@/modules/product-center/types/v2'

interface Props {
  state: ProductState | ProductStateLite | null
  loading?: boolean
  /** 台账单元格模式：紧凑三行 */
  dense?: boolean
  /** 详情卡模式：额外展示阻断原因与可用动作 */
  showBlocking?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  loading: false,
  dense: false,
  showBlocking: false,
})

const emit = defineEmits<{
  (e: 'action', action: AllowedAction): void
}>()

const lifecycleDict = useDict('LIFECYCLE_STAGE')
const approvalTypeDict = useDict('APPROVAL_TYPE')
const approvalStatusDict = useDict('APPROVAL_STATUS')
const listingDict = useDict('GLOBAL_LISTING_STATUS')
const salesDict = useDict('SALES_STATUS')
const completenessDict = useDict('COMPLETENESS_STATUS')

const s = computed(() => props.state ?? null)

const currentApprovalText = computed(() => {
  const c = s.value?.currentApproval
  if (!c) return ''
  const type = approvalTypeDict.labelOf(c.type)
  const status = approvalStatusDict.labelOf(c.status)
  return [type, status].filter(Boolean).join(' · ')
})

const lastApprovedText = computed(() => {
  const c = s.value?.lastApprovedApproval
  if (!c) return ''
  const type = approvalTypeDict.labelOf(c.type)
  const status = approvalStatusDict.labelOf(c.status)
  return [type, status].filter(Boolean).join(' · ')
})

const channelText = computed(() => {
  const c = s.value?.channelPublishSummary
  if (!c) return ''
  return `${c.published ?? 0} / ${c.total ?? 0}`
})

const issueText = computed(() => {
  const i = s.value?.issueSummary
  if (!i) return ''
  return `总 ${i.total ?? 0} · 在募 ${i.raising ?? 0} · 已成立 ${i.established ?? 0} · 存续 ${i.inForce ?? 0} · 未成立 ${i.failed ?? 0} · 终止 ${i.terminated ?? 0}`
})

const attachmentText = computed(() => {
  const a = s.value?.attachmentSummary
  if (!a) return ''
  return `${completenessDict.labelOf(a.status)}（${a.passed ?? 0}/${a.total ?? 0}）`
})

const quotaText = computed(() => {
  const q = s.value?.quotaSummary
  if (!q) return ''
  if (q.control === false) return '不控制额度'
  return `${q.availableAmount} / ${q.totalAmount} ${q.unit}`
})

const enabledActions = computed<AllowedAction[]>(() =>
  (s.value?.allowedActions ?? []).filter((a) => a.enabled),
)
</script>

<template>
  <div class="pstate" :class="{ 'pstate--dense': dense, 'is-loading': loading }">
    <template v-if="s">
      <div class="pstate__row">
        <span class="pstate__label">生命周期</span>
        <StatusTag v-if="s.lifecycleStage" :theme="(lifecycleDict.themeOf(s.lifecycleStage) as any)">
          {{ lifecycleDict.labelOf(s.lifecycleStage) }}
        </StatusTag>
        <span v-else class="pstate__empty">—</span>
      </div>

      <div class="pstate__row">
        <span class="pstate__label">当前审批</span>
        <template v-if="s.currentApproval">
          <StatusTag :theme="(approvalStatusDict.themeOf(s.currentApproval.status) as any)">
            {{ currentApprovalText }}
          </StatusTag>
        </template>
        <span v-else class="pstate__empty">—</span>
        <span v-if="lastApprovedText" class="pstate__sub">最近通过：{{ lastApprovedText }}</span>
      </div>

      <div class="pstate__row">
        <span class="pstate__label">上下架 / 销售</span>
        <StatusTag v-if="s.globalListingStatus" :theme="(listingDict.themeOf(s.globalListingStatus) as any)">
          {{ listingDict.labelOf(s.globalListingStatus) }}
        </StatusTag>
        <StatusTag v-if="s.salesStatus" :theme="(salesDict.themeOf(s.salesStatus) as any)">
          {{ salesDict.labelOf(s.salesStatus) }}
        </StatusTag>
        <StatusTag v-if="s.suspendFlag" theme="warning">暂停销售</StatusTag>
      </div>

      <div v-if="!dense" class="pstate__row">
        <span class="pstate__label">渠道发布</span>
        <span class="pstate__value">{{ channelText || '—' }}</span>
      </div>

      <div v-if="!dense" class="pstate__row">
        <span class="pstate__label">期次</span>
        <span class="pstate__value">{{ issueText || '—' }}</span>
      </div>

      <div v-if="!dense" class="pstate__row">
        <span class="pstate__label">1+9 文件</span>
        <span class="pstate__value">{{ attachmentText || '—' }}</span>
      </div>

      <div v-if="!dense" class="pstate__row">
        <span class="pstate__label">额度可用</span>
        <span class="pstate__value">{{ quotaText || '—' }}</span>
      </div>

      <div v-if="showBlocking && s.blockingReasons?.length" class="pstate__blocking">
        <div class="pstate__blocking-title">阻断原因</div>
        <ul>
          <li v-for="b in s.blockingReasons" :key="b.code + (b.field ?? '')">
            {{ b.message }}
          </li>
        </ul>
      </div>

      <div v-if="showBlocking && enabledActions.length" class="pstate__actions">
        <!-- TODO(第二阶段：动作接口上线后对接) 点击后由父级分发到 POST /v2/products/{id}/actions/{code} -->
        <button v-for="a in enabledActions" :key="a.code" type="button" class="pstate__btn"
          @click="emit('action', a)">
          {{ a.label }}
        </button>
      </div>
    </template>

    <span v-else class="pstate__empty">—</span>
  </div>
</template>

<style scoped>
.pstate {
  display: flex;
  flex-direction: column;
  gap: 6px;
  font-size: 13px;
}

.pstate--dense {
  gap: 4px;
}

.pstate__row {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}

.pstate__label {
  color: var(--text-tertiary);
  min-width: 76px;
}

.pstate__value {
  color: var(--text-primary);
}

.pstate__sub {
  color: var(--text-tertiary);
  font-size: 12px;
}

.pstate__empty {
  color: var(--text-tertiary);
}

.pstate__blocking {
  margin-top: 4px;
  padding: 6px 8px;
  background: var(--warning-soft);
  border-radius: 4px;
  color: var(--text-primary);
}

.pstate__blocking-title {
  font-weight: 600;
  margin-bottom: 2px;
}

.pstate__blocking ul {
  margin: 0;
  padding-left: 16px;
}

.pstate__actions {
  display: flex;
  gap: 8px;
  margin-top: 4px;
  flex-wrap: wrap;
}

.pstate__btn {
  border: 1px solid var(--border);
  background: var(--bg-surface);
  border-radius: 4px;
  padding: 2px 10px;
  cursor: pointer;
  font-size: 12px;
}

.pstate.is-loading {
  opacity: 0.6;
}
</style>
