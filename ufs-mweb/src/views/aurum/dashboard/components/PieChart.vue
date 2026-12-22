<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useECharts } from '@/composables/useECharts'

const chartRef = ref<HTMLElement | null>(null)
const { initChart } = useECharts(chartRef)

onMounted(() => {
  setTimeout(() => {
    initChart({
      tooltip: {
        trigger: 'item', backgroundColor: 'rgba(28, 18, 48, 0.92)', borderWidth: 0,
        textStyle: { color: '#fff', fontSize: 11 },
        formatter: (params: any) => `<div style="font-size:10px;color:rgba(255,255,255,.7)">${params.name}</div><div style="font-size:12px;font-weight:600;margin-top:2px">¥${params.value}亿 (${params.percent}%)</div>`
      },
      legend: { orient: 'vertical', right: 10, top: 'center', itemWidth: 8, itemHeight: 8, textStyle: { color: '#5E5876', fontSize: 11 }, itemGap: 12 },
      series: [{
        type: 'pie', radius: ['48%', '74%'], center: ['35%', '50%'], avoidLabelOverlap: true,
        itemStyle: { borderRadius: 4, borderColor: '#FEFDFF', borderWidth: 2 },
        label: { show: false },
        emphasis: { label: { show: false }, itemStyle: { shadowBlur: 10, shadowOffsetX: 0, shadowColor: 'rgba(28, 18, 48, 0.15)' }, scaleSize: 4 },
        data: [
          { value: 486, name: '定期存款', itemStyle: { color: '#6B3FBF' } },
          { value: 312, name: '活期存款', itemStyle: { color: '#8A56C6' } },
          { value: 198, name: '大额存单', itemStyle: { color: '#B895D6' } },
          { value: 156, name: '结构性存款', itemStyle: { color: '#D5B8E8' } },
          { value: 134, name: '其他', itemStyle: { color: '#E8D5F2' } }
        ]
      }]
    })
  }, 100)
})
</script>

<template>
  <div class="chart-block narrow">
    <div class="chart-head">
      <h3 class="chart-title">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round">
          <path d="M12 2a10 10 0 1 0 10 10H12V2z" />
        </svg>
        产品类型分布
      </h3>
      <span class="chart-tag">占比</span>
    </div>
    <div class="chart-container" ref="chartRef"></div>
  </div>
</template>

<style scoped>
.chart-block {
  flex: 1;
  min-width: 0;
}

.chart-block.narrow {
  flex: 1.05;
  max-width: 380px;
}

.chart-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 8px;
  padding: 0 2px;
}

.chart-title {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--text-primary);
  display: flex;
  align-items: center;
  gap: 7px;
}

.chart-title svg {
  width: 13px;
  height: 13px;
  color: var(--primary);
}

.chart-tag {
  font-size: 10px;
  color: var(--text-tertiary);
  background: var(--bg-subtle);
  padding: 2px 8px;
  border-radius: 999px;
  font-weight: 500;
  border: 1px solid var(--border);
}

.chart-container {
  width: 100%;
  height: 220px;
  background: transparent;
}
</style>
