<script setup lang="ts">
// ============================================================
// AttachmentItemTable.vue · 1+9 逐项文件
// 契约：GET /v2/products/{id}/sale-files?paramVersionId=
//   summary.status 由后端汇总（前端只展示，不自己算）
//   items[].genStatus → ATTACHMENT_GEN_STATUS 字典
//   items[].verifyStatus → COMPLETENESS_STATUS 字典
//   items[].allowedActions → 行内按钮
// ============================================================
import { computed, ref, watch } from 'vue'
import StatusTag from '@/components/aurum/StatusTag.vue'
import { useDict } from '@/composables/useDict'
import { v2Api } from '@/modules/product-center/api/v2'
import type { AppError } from '@/types/api'
import type { AllowedAction, SaleFileItem, SaleFileResp } from '@/modules/product-center/types/v2'

interface Props {
  productId: string
  paramVersionId?: string
  readonly?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  paramVersionId: undefined,
  readonly: false,
})

const emit = defineEmits<{
  (e: 'action', payload: { item: SaleFileItem; action: AllowedAction }): void
  (e: 'loaded', summary: SaleFileResp['summary']): void
}>()

const genDict = useDict('ATTACHMENT_GEN_STATUS')
const verifyDict = useDict('COMPLETENESS_STATUS')
const sourceDict = useDict('FILE_SOURCE_MODE')
const ruleSourceDict = useDict('ATTACHMENT_RULE_SOURCE')

const items = ref<SaleFileItem[]>([])
const summary = ref<SaleFileResp['summary'] | null>(null)
const loading = ref(false)
const error = ref<AppError | null>(null)

async function load() {
  if (!props.productId) {
    items.value = []
    summary.value = null
    return
  }
  loading.value = true
  error.value = null
  try {
    const res = await v2Api.saleFiles(props.productId, {
      paramVersionId: props.paramVersionId,
    })
    items.value = res.data?.items ?? []
    summary.value = res.data?.summary ?? null
    if (summary.value) emit('loaded', summary.value)
  } catch (e) {
    error.value = e as AppError
    items.value = []
    summary.value = null
    console.warn('[AttachmentItemTable] 加载 1+9 文件失败', e)
  } finally {
    loading.value = false
  }
}

watch(() => [props.productId, props.paramVersionId], load, { immediate: true })

const summaryTags = computed(() => {
  const s = summary.value
  if (!s) return []
  return [
    { key: 'total', label: '总数', value: s.total },
    { key: 'passed', label: '通过', value: s.passed },
    { key: 'failed', label: '未通过', value: s.failed },
    { key: 'waived', label: '豁免', value: s.waived },
    { key: 'pending', label: '待处理', value: s.pending },
  ]
})
</script>

<template>
  <section class="att">
    <header class="att__header">
      <div class="att__summary">
        <span class="att__summary-label">1+9 状态</span>
        <StatusTag v-if="summary" :theme="(verifyDict.themeOf(summary.status) as any)">
          {{ verifyDict.labelOf(summary.status) }}
        </StatusTag>
        <span v-for="t in summaryTags" :key="t.key" class="att__count">
          {{ t.label }} {{ t.value }}
        </span>
      </div>
      <button type="button" class="att__refresh" :disabled="loading" @click="load">刷新</button>
    </header>

    <div class="att__table-wrap">
      <table class="att__table">
        <thead>
          <tr>
            <th>序号</th>
            <th>材料项</th>
            <th>编码</th>
            <th>必需</th>
            <th>来源方式</th>
            <th>规则来源</th>
            <th>规则版本</th>
            <th>模板版本</th>
            <th>文件版本</th>
            <th>生成状态</th>
            <th>校验状态</th>
            <th>豁免原因</th>
            <th>复核人 / 时间</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="it in items" :key="it.itemCode">
            <td>{{ it.seqNo }}</td>
            <td>{{ it.itemName }}</td>
            <td class="att__mono">{{ it.itemCode }}</td>
            <td>{{ it.required ? '是' : '否' }}</td>
            <td>{{ sourceDict.labelOf(it.sourceMode) || '—' }}</td>
            <td>{{ ruleSourceDict.labelOf(it.ruleSource) || '—' }}</td>
            <td>{{ it.ruleVersion || '—' }}</td>
            <td>{{ it.templateVersion || '—' }}</td>
            <td>{{ it.fileVersion ?? '—' }}</td>
            <td>
              <StatusTag v-if="it.genStatus" :theme="(genDict.themeOf(it.genStatus) as any)">
                {{ genDict.labelOf(it.genStatus) }}
              </StatusTag>
              <span v-else>—</span>
            </td>
            <td>
              <StatusTag v-if="it.verifyStatus" :theme="(verifyDict.themeOf(it.verifyStatus) as any)">
                {{ verifyDict.labelOf(it.verifyStatus) }}
              </StatusTag>
              <span v-else>—</span>
            </td>
            <td class="att__wrap">{{ it.waiverReason || '—' }}</td>
            <td>{{ it.reviewer || '—' }}<template v-if="it.reviewTime"> / {{ it.reviewTime }}</template></td>
            <td class="att__ops">
              <!-- TODO(第二阶段：动作接口上线后对接) generate / upload / waive / verify -->
              <button v-for="a in it.allowedActions || []" :key="a.code" type="button" class="att__op"
                :disabled="readonly || !a.enabled" :title="a.enabled ? '' : (a.message || a.reasonCode || '')"
                @click="emit('action', { item: it, action: a })">
                {{ a.label }}
              </button>
            </td>
          </tr>
          <tr v-if="!items.length">
            <td colspan="14" class="att__empty">
              {{ loading ? '加载中…' : '暂无文件项' }}
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </section>
</template>

<style scoped>
.att {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.att__header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
}

.att__summary {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  font-size: 13px;
}

.att__summary-label {
  color: var(--text-tertiary);
}

.att__count {
  color: var(--text-tertiary);
  font-size: 12px;
}

.att__refresh {
  border: 1px solid var(--border);
  background: var(--bg-surface);
  border-radius: 4px;
  padding: 2px 10px;
  cursor: pointer;
  font-size: 12px;
}

.att__table-wrap {
  overflow-x: auto;
  border: 1px solid var(--border);
  border-radius: 6px;
}

.att__table {
  width: 100%;
  border-collapse: collapse;
  font-size: 12px;
  white-space: nowrap;
}

.att__table th,
.att__table td {
  padding: 6px 8px;
  border-bottom: 1px solid var(--border);
  text-align: left;
}

.att__table th {
  background: var(--bg-subtle);
  color: var(--text-tertiary);
  font-weight: 500;
}

.att__mono {
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: 11px;
}

.att__wrap {
  white-space: normal;
  max-width: 180px;
}

.att__ops {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.att__op {
  border: 1px solid var(--border);
  background: var(--bg-surface);
  border-radius: 4px;
  padding: 1px 8px;
  font-size: 12px;
  cursor: pointer;
}

.att__op:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.att__empty {
  text-align: center;
  color: var(--text-tertiary);
  padding: 16px 0;
}
</style>
