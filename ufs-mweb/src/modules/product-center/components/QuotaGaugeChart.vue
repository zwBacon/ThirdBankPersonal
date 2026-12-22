<script setup lang="ts">
import { ref, onMounted, watch, computed } from 'vue'
import { useECharts } from '@/composables/useECharts'

const props = withDefaults(
  defineProps<{
    /** 总额度（万元） */
    total: number
    /** 已售（万元） */
    sold: number
    /** 冻结（万元） */
    frozen?: number
    /** 剩余额度预警阈值（%），默认 20 */
    threshold?: number
    height?: string
  }>(),
  {
    frozen: 0,
    threshold: 20,
    height: '200px',
  },
)

const chartRef = ref<HTMLElement | null>(null)
const { initChart, setOption } = useECharts(chartRef)

/** 使用率：已售 / 总额 */
const usageRate = computed(() => {
  if (props.total <= 0) return 0
  return Math.round((props.sold / props.total) * 1000) / 10
})

/** 剩余额度是否低于阈值 */
const isWarning = computed(() => {
  const remaining = props.total - props.sold - props.frozen
  return remaining <= (props.total * props.threshold) / 100
})

/** 根据使用率决定主色 */
const gaugeColor = computed(() => {
  if (usageRate.value >= 90) return '#C62828'
  if (usageRate.value >= 75) return '#B76E00'
  return '#5B2D8E'
})

function render() {
  initChart({
    series: [
      {
        type: 'gauge',
        startAngle: 210,
        endAngle: -30,
        min: 0,
        max: 100,
        radius: '95%',
        center: ['50%', '60%'],
        progress: {
          show: true,
          width: 14,
          roundCap: true,
          itemStyle: { color: gaugeColor.value },
        },
        axisLine: {
          lineStyle: { width: 14, color: [[1, 'rgba(26,26,46,.06)']] },
          roundCap: true,
        },
        axisTick: { show: false },
        splitLine: { show: false },
        axisLabel: { show: false },
        pointer: { show: false },
        anchor: { show: false },
        detail: {
          valueAnimation: true,
          offsetCenter: [0, '0%'],
          formatter: (v: number) => `{val|${v}%}\n{label|额度使用率}`,
          rich: {
            val: {
              fontSize: 26,
              fontWeight: 700,
              color: '#1A1A2E',
              fontFamily: 'Aeonik, Outfit, sans-serif',
              lineHeight: 32,
            },
            label: { fontSize: 10.5, color: '#8A8AAA', lineHeight: 18 },
          },
        },
        data: [{ value: usageRate.value }],
      },
    ],
  } as never)
}

onMounted(() => {
  setTimeout(render, 50)
})

watch(
  () => [props.total, props.sold, props.frozen],
  () => {
    setOption({
      series: [
        {
          progress: { itemStyle: { color: gaugeColor.value } },
          data: [{ value: usageRate.value }],
        },
      ],
    } as never)
  },
)
</script>

<template>
  <div class="quota-gauge">
    <div class="gauge-chart" :style="{ height }" ref="chartRef"></div>
    <div class="gauge-meta">
      <div class="meta-item">
        <span class="meta-label">总额度</span>
        <span class="meta-value num">¥{{ total.toLocaleString() }}万</span>
      </div>
      <div class="meta-item">
        <span class="meta-label">已售</span>
        <span class="meta-value num sold">¥{{ sold.toLocaleString() }}万</span>
      </div>
      <div class="meta-item">
        <span class="meta-label">冻结</span>
        <span class="meta-value num frozen">¥{{ frozen.toLocaleString() }}万</span>
      </div>
      <div class="meta-item">
        <span class="meta-label">剩余</span>
        <span class="meta-value num remain">
          ¥{{ Math.max(total - sold - frozen, 0).toLocaleString() }}万
        </span>
      </div>
    </div>
    <div v-if="isWarning" class="gauge-warning">
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round"
        stroke-linejoin="round">
        <path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z" />
        <path d="M12 9v4M12 17h.01" />
      </svg>
      剩余额度低于预警阈值 {{ threshold }}%
    </div>
  </div>
</template>

<style scoped>
.quota-gauge {
  display: flex;
  flex-direction: column;
  align-items: center;
}

.gauge-chart {
  width: 100%;
}

.gauge-meta {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 8px;
  width: 100%;
  margin-top: 8px;
}

.meta-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  padding: 8px 4px;
  background: rgba(26, 26, 46, 0.025);
  border-radius: 8px;
}

.meta-label {
  font-size: 10px;
  color: #8a8aaa;
}

.meta-value {
  font-size: 12px;
  font-weight: 600;
  color: #1a1a2e;
}

.meta-value.sold {
  color: #5b2d8e;
}

.meta-value.frozen {
  color: #b76e00;
}

.meta-value.remain {
  color: #2e7d32;
}

.num {
  font-variant-numeric: tabular-nums;
}

.gauge-warning {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 10px;
  padding: 6px 12px;
  font-size: 10.5px;
  font-weight: 600;
  color: #c62828;
  background: rgba(198, 40, 40, 0.08);
  border-radius: 7px;
}

.gauge-warning svg {
  width: 13px;
  height: 13px;
}
</style>
