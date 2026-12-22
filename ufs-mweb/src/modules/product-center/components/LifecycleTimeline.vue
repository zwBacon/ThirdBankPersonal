<script setup lang="ts">
// ============================================================
// LifecycleTimeline.vue · 生命周期时间线（只读）
// 契约：GET /v2/product-lifecycles/{productId}/events
// 约束：事件标题/摘要/来源全部由后端给；前端只排序与渲染
// ============================================================
import { onMounted, ref, watch } from 'vue'
import { v2Api } from '@/modules/product-center/api/v2'
import type { AppError } from '@/types/api'
import type { LifecycleEvent } from '@/modules/product-center/types/v2'

interface Props {
  productId: string
}

const props = defineProps<Props>()

const emit = defineEmits<{
  (e: 'load-error', err: unknown): void
}>()

const events = ref<LifecycleEvent[]>([])
const loading = ref(false)
const error = ref<AppError | null>(null)

function detailEntries(e: LifecycleEvent): Array<[string, string]> {
  const d = e.detail
  if (!d || typeof d !== 'object') return []
  return Object.entries(d).map(([k, v]) => [k, typeof v === 'object' ? JSON.stringify(v) : String(v ?? '')])
}

async function load() {
  if (!props.productId) {
    events.value = []
    return
  }
  loading.value = true
  error.value = null
  try {
    const res = await v2Api.lifecycleEvents(props.productId)
    const list = res.data?.events ?? []
    // 只做排序，不改写内容
    events.value = [...list].sort((a, b) => (a.occurredAt < b.occurredAt ? 1 : -1))
  } catch (e) {
    error.value = e as AppError
    events.value = []
    emit('load-error', e)
    console.warn('[LifecycleTimeline] 加载事件失败', e)
  } finally {
    loading.value = false
  }
}

onMounted(load)
watch(() => props.productId, load)
</script>

<template>
  <section class="pltl">
    <header class="pltl__header">
      <h4 class="pltl__title">生命周期</h4>
      <span v-if="loading" class="pltl__muted">加载中…</span>
    </header>

    <ul v-if="events.length" class="pltl__list">
      <li v-for="e in events" :key="e.eventId" class="pltl__item">
        <div class="pltl__dot" />
        <div class="pltl__body">
          <div class="pltl__line">
            <strong class="pltl__label">{{ e.eventLabel }}</strong>
            <span class="pltl__time">{{ e.occurredAt }}</span>
            <span v-if="e.source" class="pltl__source">{{ e.source }}</span>
          </div>
          <div v-if="e.summary" class="pltl__summary">{{ e.summary }}</div>
          <div v-if="e.operator || e.targetId" class="pltl__meta">
            <span v-if="e.operator">{{ e.operator.name }}<template v-if="e.operator.dept"> · {{ e.operator.dept }}</template></span>
            <span v-if="e.targetId">对象：{{ e.targetType || '—' }} / {{ e.targetId }}</span>
          </div>
          <dl v-if="detailEntries(e).length" class="pltl__detail">
            <template v-for="[k, v] in detailEntries(e)" :key="k">
              <dt>{{ k }}</dt>
              <dd>{{ v }}</dd>
            </template>
          </dl>
        </div>
      </li>
    </ul>

    <p v-else-if="!loading" class="pltl__muted">暂无生命周期事件</p>
  </section>
</template>

<style scoped>
.pltl {
  padding: 12px 16px;
  background: var(--bg-surface);
  border: 1px solid var(--border);
  border-radius: 6px;
}

.pltl__header {
  display: flex;
  align-items: baseline;
  gap: 8px;
  margin-bottom: 8px;
}

.pltl__title {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
}

.pltl__muted {
  color: var(--text-tertiary);
  font-size: 12px;
}

.pltl__list {
  list-style: none;
  margin: 0;
  padding: 0 0 0 6px;
}

.pltl__item {
  position: relative;
  padding: 0 0 14px 16px;
  border-left: 1px solid var(--border);
}

.pltl__item:last-child {
  border-left-color: transparent;
  padding-bottom: 0;
}

.pltl__dot {
  position: absolute;
  left: -4px;
  top: 4px;
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--primary);
}

.pltl__line {
  display: flex;
  align-items: baseline;
  gap: 8px;
  flex-wrap: wrap;
}

.pltl__label {
  font-size: 13px;
}

.pltl__time,
.pltl__source,
.pltl__meta {
  color: var(--text-tertiary);
  font-size: 12px;
}

.pltl__summary {
  font-size: 13px;
  margin-top: 2px;
}

.pltl__meta {
  margin-top: 2px;
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.pltl__detail {
  display: grid;
  grid-template-columns: auto 1fr;
  gap: 2px 10px;
  margin: 6px 0 0;
  font-size: 12px;
  color: var(--text-tertiary);
}

.pltl__detail dd {
  margin: 0;
  color: var(--text-primary);
}
</style>
