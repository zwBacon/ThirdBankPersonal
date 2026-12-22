<script setup lang="ts">
// [新增] 契约要求 · ECharts 6 统一封装（跨模块共享）
// 来源：FRONTEND_SPEC v1.2.3 §9（ECharts 6）
// 用途：P1 产品看板 / P17 销售统计 / P18 收益分析 / P19 客户持有
// 说明：基于 useECharts 组合式（已存在）+ 空态/错误态 UI
import { onMounted, ref, watch } from 'vue'
import type { EChartsOption } from 'echarts'
import { useECharts } from '@/composables/useECharts'
import Loading from '@/components/Loading.vue'
import EmptyState from '@/components/EmptyState.vue'
import ErrorState from '@/components/ErrorState.vue'
import type { AppError } from '@/types/api'

interface Props {
  option: EChartsOption | null
  height?: string
  loading?: boolean
  error?: AppError | null
  empty?: boolean
  emptyText?: string
}

const props = withDefaults(defineProps<Props>(), {
  height: '260px',
  loading: false,
  error: null,
  empty: false,
  emptyText: '暂无数据',
})

const emit = defineEmits<{
  (e: 'retry'): void
}>()

const chartRef = ref<HTMLElement | null>(null)
const { initChart, setOption } = useECharts(chartRef)

onMounted(() => {
  if (props.option && !props.loading && !props.error && !props.empty) {
    initChart(props.option)
  }
})

watch(
  () => props.option,
  (opt) => {
    if (!opt || props.loading || props.error || props.empty) return
    if (chartRef.value) {
      // 已存在实例：增量更新
      setOption(opt, true)
    }
  },
)

watch(
  () => [props.loading, props.error, props.empty],
  ([loading, error, empty]) => {
    if (loading || error || empty) return
    if (props.option && chartRef.value) {
      initChart(props.option)
    }
  },
)
</script>

<template>
  <div class="au-echart" :style="{ height }">
    <Loading v-if="loading" text="图表加载中…" />
    <ErrorState v-else-if="error" :error="error" @retry="emit('retry')" />
    <EmptyState v-else-if="empty" :title="emptyText" />
    <div v-show="!loading && !error && !empty" ref="chartRef" class="au-echart__canvas"></div>
  </div>
</template>

<style scoped>
.au-echart {
  position: relative;
  width: 100%;
  min-height: 200px;
}

.au-echart__canvas {
  width: 100%;
  height: 100%;
}
</style>
