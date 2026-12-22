<script setup lang="ts">
import { computed } from 'vue'
import { PAGE_SIZE_OPTIONS } from '@/utils/constants'

const props = withDefaults(
  defineProps<{
    page: number
    pageSize: number
    total: number
    sizeOptions?: readonly number[]
  }>(),
  {
    sizeOptions: () => PAGE_SIZE_OPTIONS,
  },
)

const emit = defineEmits<{
  (e: 'update:page', v: number): void
  (e: 'update:pageSize', v: number): void
  (e: 'change', page: number): void
}>()

const totalPages = computed(() => Math.max(1, Math.ceil(props.total / props.pageSize)))

const pageList = computed<(number | '...')[]>(() => {
  const tp = totalPages.value
  const cur = props.page
  const out: (number | '...')[] = []
  if (tp <= 7) {
    for (let i = 1; i <= tp; i++) out.push(i)
    return out
  }
  out.push(1)
  if (cur > 4) out.push('...')
  const start = Math.max(2, cur - 1)
  const end = Math.min(tp - 1, cur + 1)
  for (let i = start; i <= end; i++) out.push(i)
  if (cur < tp - 3) out.push('...')
  out.push(tp)
  return out
})

function go(p: number) {
  if (p < 1 || p > totalPages.value || p === props.page) return
  emit('update:page', p)
  emit('change', p)
}

function changeSize(e: Event) {
  const size = Number((e.target as HTMLSelectElement).value)
  emit('update:pageSize', size)
  emit('update:page', 1)
  emit('change', 1)
}
</script>

<template>
  <nav class="au-pagination" aria-label="分页">
    <span class="au-pagination-info">
      共 <b>{{ total }}</b> 条 · 第 <b>{{ page }}</b> / <b>{{ totalPages }}</b> 页
    </span>
    <div class="au-pagination-btns">
      <button class="au-page-btn" :disabled="page <= 1" @click="go(page - 1)">上一页</button>
      <button v-for="(p, i) in pageList" :key="i" class="au-page-btn num" :class="{ active: p === page }"
        :disabled="p === '...'" @click="typeof p === 'number' && go(p)">
        {{ p }}
      </button>
      <button class="au-page-btn" :disabled="page >= totalPages" @click="go(page + 1)">下一页</button>
      <select class="au-filter-select" :value="pageSize" @change="changeSize">
        <option v-for="s in sizeOptions" :key="s" :value="s">{{ s }} 条/页</option>
      </select>
    </div>
  </nav>
</template>
