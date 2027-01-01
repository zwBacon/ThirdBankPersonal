<script setup lang="ts">
import { computed } from 'vue'
import type { YdPaginationEmits, YdPaginationProps } from './types'
import { PAGE_SIZE_OPTIONS } from '@/common/utils/constants'

const props = withDefaults(defineProps<YdPaginationProps>(), {
  pageNum: 1,
  pageSize: 10,
  total: 0,
  pageSizes: () => [...PAGE_SIZE_OPTIONS],
  disabled: false,
  showTotal: true,
  showSizeChanger: true,
})

const emit = defineEmits<YdPaginationEmits>()

const totalPages = computed(() => Math.max(1, Math.ceil(Number(props.total) / props.pageSize)))

const pageList = computed<Array<number | '...'>>(() => {
  const pages = totalPages.value
  const current = props.pageNum
  const list: Array<number | '...'> = []

  if (pages <= 7) {
    for (let page = 1; page <= pages; page += 1) list.push(page)
    return list
  }

  list.push(1)
  if (current > 4) list.push('...')
  const start = Math.max(2, current - 1)
  const end = Math.min(pages - 1, current + 1)
  for (let page = start; page <= end; page += 1) list.push(page)
  if (current < pages - 3) list.push('...')
  list.push(pages)
  return list
})

function go(page: number) {
  if (props.disabled || page < 1 || page > totalPages.value || page === props.pageNum) return
  emit('update:pageNum', page)
  emit('change', page, props.pageSize)
}

function changeSize(event: Event) {
  const size = Number((event.target as HTMLSelectElement).value)
  if (props.disabled || size === props.pageSize) return
  emit('update:pageSize', size)
  emit('update:pageNum', 1)
  emit('change', 1, size)
}
</script>

<template>
  <nav class="yd-pagination" aria-label="分页">
    <span v-if="showTotal" class="yd-pagination__info">
      共 <b>{{ total }}</b> 条 · 第 <b>{{ pageNum }}</b> / <b>{{ totalPages }}</b> 页
    </span>

    <div class="yd-pagination__actions">
      <button type="button" class="yd-pagination__btn" :disabled="disabled || pageNum <= 1" @click="go(pageNum - 1)">
        上一页
      </button>
      <button
        v-for="(page, index) in pageList"
        :key="`${page}-${index}`"
        type="button"
        class="yd-pagination__btn yd-pagination__btn--num"
        :class="{ 'is-active': page === pageNum }"
        :disabled="disabled || page === '...'"
        @click="typeof page === 'number' && go(page)"
      >
        {{ page }}
      </button>
      <button
        type="button"
        class="yd-pagination__btn"
        :disabled="disabled || pageNum >= totalPages"
        @click="go(pageNum + 1)"
      >
        下一页
      </button>
      <select
        v-if="showSizeChanger"
        class="yd-control yd-control--sm yd-pagination__size"
        :value="pageSize"
        :disabled="disabled"
        @change="changeSize"
      >
        <option v-for="size in pageSizes" :key="size" :value="size">{{ size }} 条/页</option>
      </select>
    </div>
  </nav>
</template>

<style scoped>
.yd-pagination {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 10px 0;
  font-size: 12px;
}

.yd-pagination__info {
  color: var(--yd-text-secondary);
}

.yd-pagination__actions {
  display: flex;
  align-items: center;
  gap: 4px;
}

.yd-pagination__btn {
  min-width: 30px;
  height: 30px;
  padding: 0 8px;
  border: 1px solid var(--yd-border);
  border-radius: var(--yd-radius);
  background: var(--yd-bg-panel);
  color: var(--yd-text-primary);
  font-size: 12px;
  cursor: pointer;
  transition: all var(--yd-transition);
}

.yd-pagination__btn:hover:not(:disabled) {
  border-color: var(--yd-primary);
  color: var(--yd-primary);
}

.yd-pagination__btn.is-active {
  border-color: var(--yd-primary);
  background: var(--yd-primary);
  color: var(--yd-text-inverse);
}

.yd-pagination__btn:disabled {
  color: var(--yd-text-tertiary);
  cursor: not-allowed;
}

.yd-pagination__size {
  width: 96px;
  margin-left: 6px;
}
</style>
