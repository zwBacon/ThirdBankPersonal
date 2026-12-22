<script setup lang="ts">
import { ref, onMounted } from 'vue'
import * as echarts from 'echarts'
import { useECharts } from '@/composables/useECharts'

const chartRef = ref<HTMLElement | null>(null)
const { initChart } = useECharts(chartRef)

onMounted(() => {
  setTimeout(() => {
    initChart({
      tooltip: {
        trigger: 'axis',
        backgroundColor: 'rgba(28, 18, 48, 0.92)',
        borderWidth: 0,
        textStyle: { color: '#fff', fontSize: 11 },
        formatter: (params: any) => {
          const p = Array.isArray(params) ? params[0] : params;
          return `<div style="font-size:10px;color:rgba(255,255,255,.7)">${p.name}</div><div style="font-size:12px;font-weight:600;margin-top:2px">¥ ${p.value}亿</div>`;
        }
      },
      grid: { left: 36, right: 12, top: 16, bottom: 24 },
      xAxis: {
        type: 'category',
        data: ['1月', '2月', '3月', '4月', '5月', '6月', '7月', '8月', '9月', '10月', '11月', '12月'],
        axisLine: { lineStyle: { color: 'rgba(107, 63, 191, 0.06)' } },
        axisLabel: { color: '#9B96AE', fontSize: 9 },
        axisTick: { show: false },
        boundaryGap: false
      },
      yAxis: {
        type: 'value',
        axisLine: { show: false },
        axisTick: { show: false },
        splitLine: { lineStyle: { color: 'rgba(107, 63, 191, 0.06)', type: 'dashed' } },
        axisLabel: { color: '#9B96AE', fontSize: 9, formatter: '{value}' }
      },
      series: [{
        data: [820, 845, 890, 876, 912, 958, 1020, 1065, 1100, 1158, 1210, 1286],
        type: 'line', smooth: true, symbol: 'circle', symbolSize: 3,
        lineStyle: { color: '#6B3FBF', width: 1.5 },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(107, 63, 191, 0.12)' },
            { offset: 1, color: 'rgba(107, 63, 191, 0)' }
          ])
        },
        itemStyle: { color: '#6B3FBF', borderColor: '#FEFDFF', borderWidth: 1.5 }
      }]
    })
  }, 100)
})
</script>

<template>
  <div class="chart-block wide">
    <div class="chart-head">
      <h3 class="chart-title">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round">
          <path d="M4 4v15.2h15.6" />
          <path d="M7.4 14.6l3.4-4.2 2.9 2.4 4.5-5.6" />
        </svg>
        存款趋势
      </h3>
      <span class="chart-tag">近12个月</span>
    </div>
    <div class="chart-container" ref="chartRef"></div>
  </div>
</template>

<style scoped>
.chart-block {
  flex: 1;
  min-width: 0;
}

.chart-block.wide {
  flex: 2;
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
