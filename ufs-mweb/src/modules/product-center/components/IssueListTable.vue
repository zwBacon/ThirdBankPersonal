<script setup lang="ts">
// ============================================================
// IssueListTable.vue · 期次列表
// 契约：GET /v2/products/{id}/issues
//   · status → ISSUE_LIFECYCLE_STATUS 字典
//   · 可售形态：优先展示 saleLabel；颜色取 SALE_MODE 字典 theme
//   · 期次额度只读展示；行内按钮来自 allowedActions
// ============================================================
import { ref, watch } from 'vue'
import StatusTag from '@/components/aurum/StatusTag.vue'
import { useDict } from '@/composables/useDict'
import { v2Api } from '@/modules/product-center/api/v2'
import type { AppError } from '@/types/api'
import type { AllowedAction, IssueItem } from '@/modules/product-center/types/v2'

interface Props {
  productId: string
  issueLifecycleStatus?: string
  includeHistory?: boolean
  readonly?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  issueLifecycleStatus: undefined,
  includeHistory: false,
  readonly: false,
})

const emit = defineEmits<{
  (e: 'action', payload: { issue: IssueItem; action: AllowedAction }): void
}>()

const statusDict = useDict('ISSUE_LIFECYCLE_STATUS')
const saleModeDict = useDict('SALE_MODE')

const issues = ref<IssueItem[]>([])
const loading = ref(false)
const error = ref<AppError | null>(null)

async function load() {
  if (!props.productId) {
    issues.value = []
    return
  }
  loading.value = true
  error.value = null
  try {
    const res = await v2Api.issues(props.productId, {
      issueLifecycleStatus: props.issueLifecycleStatus,
      includeHistory: props.includeHistory,
    })
    issues.value = res.data?.list ?? []
  } catch (e) {
    error.value = e as AppError
    issues.value = []
    console.warn('[IssueListTable] 加载期次失败', e)
  } finally {
    loading.value = false
  }
}

watch(
  () => [props.productId, props.issueLifecycleStatus, props.includeHistory],
  load,
  { immediate: true },
)
</script>

<template>
  <section class="iss">
    <header class="iss__header">
      <h4 class="iss__title">期次</h4>
      <span v-if="loading" class="iss__muted">加载中…</span>
    </header>

    <div class="iss__table-wrap">
      <table class="iss__table">
        <thead>
          <tr>
            <th>期次代码</th>
            <th>期次名称</th>
            <th>状态</th>
            <th>募集起止</th>
            <th>成立条件</th>
            <th>计划额</th>
            <th>已募集</th>
            <th>期次额度 / 可用</th>
            <th>利率</th>
            <th>参数版本</th>
            <th>文件版本</th>
            <th>渠道</th>
            <th>可售形态</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="it in issues" :key="it.issueId">
            <td class="iss__mono">{{ it.issueCode }}</td>
            <td>{{ it.issueName }}</td>
            <td>
              <StatusTag v-if="it.status" :theme="(statusDict.themeOf(it.status) as any)">
                {{ statusDict.labelOf(it.status) }}
              </StatusTag>
              <span v-else>—</span>
            </td>
            <td>
              <span v-if="it.raiseStartDate || it.raiseEndDate">
                {{ it.raiseStartDate || '—' }} ~ {{ it.raiseEndDate || '—' }}
              </span>
              <span v-else>—</span>
            </td>
            <td class="iss__wrap">{{ it.establishCondition || '—' }}</td>
            <td>{{ it.plannedAmount ?? '—' }}</td>
            <td>{{ it.subscribedAmount ?? '—' }}</td>
            <td>
              <span v-if="it.quotaTotal != null">{{ it.quotaTotal }} / {{ it.quotaAvailable ?? '—' }}</span>
              <span v-else>—</span>
            </td>
            <td>{{ it.rateSummary || '—' }}</td>
            <td>{{ it.paramVersionId || '—' }}</td>
            <td>{{ it.attachmentVersionId || '—' }}</td>
            <td>
              <span v-if="it.channels?.length" class="iss__channels">
                <StatusTag v-for="c in it.channels" :key="c.channelCode" theme="default">
                  {{ c.channelCode }}
                </StatusTag>
              </span>
              <span v-else>—</span>
            </td>
            <td>
              <!-- 契约：saleLabel 优先展示，颜色查 SALE_MODE -->
              <StatusTag v-if="it.saleLabel" :theme="(saleModeDict.themeOf(it.saleMode) as any)">
                {{ it.saleLabel }}
              </StatusTag>
              <span v-else>—</span>
            </td>
            <td class="iss__ops">
              <!-- TODO(第二阶段：动作接口上线后对接) issue-establish / issue-fail / terminate -->
              <button v-for="a in it.allowedActions || []" :key="a.code" type="button" class="iss__op"
                :disabled="readonly || !a.enabled" :title="a.enabled ? '' : (a.message || a.reasonCode || '')"
                @click="emit('action', { issue: it, action: a })">
                {{ a.label }}
              </button>
            </td>
          </tr>
          <tr v-if="!issues.length">
            <td colspan="14" class="iss__empty">{{ loading ? '加载中…' : '暂无期次' }}</td>
          </tr>
        </tbody>
      </table>
    </div>

    <ul v-if="issues.some((i) => i.blockingReasons?.length)" class="iss__blocking">
      <li v-for="it in issues.filter((i) => i.blockingReasons?.length)" :key="it.issueId">
        <strong>{{ it.issueCode }}：</strong>
        <span v-for="b in it.blockingReasons" :key="b.code">{{ b.message }}；</span>
      </li>
    </ul>
  </section>
</template>

<style scoped>
.iss {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.iss__header {
  display: flex;
  align-items: baseline;
  gap: 8px;
}

.iss__title {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
}

.iss__muted {
  color: var(--text-tertiary);
  font-size: 12px;
}

.iss__table-wrap {
  overflow-x: auto;
  border: 1px solid var(--border);
  border-radius: 6px;
}

.iss__table {
  width: 100%;
  border-collapse: collapse;
  font-size: 12px;
  white-space: nowrap;
}

.iss__table th,
.iss__table td {
  padding: 6px 8px;
  border-bottom: 1px solid var(--border);
  text-align: left;
}

.iss__table th {
  background: var(--bg-subtle);
  color: var(--text-tertiary);
  font-weight: 500;
}

.iss__mono {
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: 11px;
}

.iss__wrap {
  white-space: normal;
  max-width: 180px;
}

.iss__channels {
  display: inline-flex;
  gap: 4px;
}

.iss__ops {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.iss__op {
  border: 1px solid var(--border);
  background: var(--bg-surface);
  border-radius: 4px;
  padding: 1px 8px;
  font-size: 12px;
  cursor: pointer;
}

.iss__op:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.iss__empty {
  text-align: center;
  color: var(--text-tertiary);
  padding: 16px 0;
}

.iss__blocking {
  margin: 0;
  padding-left: 18px;
  color: var(--text-tertiary);
  font-size: 12px;
}
</style>
