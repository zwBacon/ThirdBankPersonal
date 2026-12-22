import { onUnmounted, watch, type Ref } from 'vue'
import * as echarts from 'echarts'

export interface UseEChartsReturn {
  initChart: (option: echarts.EChartsOption) => void
  setOption: (option: echarts.EChartsOption, notMerge?: boolean) => void
  resize: () => void
  dispose: () => void
  getInstance: () => echarts.ECharts | null
}

/**
 * ECharts 组合式函数
 * - 容器可见时自动 init 与 resize
 * - 支持 `initChart` 首次渲染，`setOption` 增量更新
 * - 组件卸载时自动 dispose
 */
export function useECharts(elRef: Ref<HTMLElement | undefined | null>): UseEChartsReturn {
  let chartInstance: echarts.ECharts | null = null
  let pendingOption: echarts.EChartsOption | null = null

  function initChart(option: echarts.EChartsOption) {
    if (!elRef.value) {
      pendingOption = option
      return
    }
    if (!chartInstance) {
      chartInstance = echarts.init(elRef.value)
    }
    chartInstance.setOption(option, true)
  }

  function setOption(option: echarts.EChartsOption, notMerge = false) {
    if (!chartInstance) {
      pendingOption = option
      return
    }
    chartInstance.setOption(option, notMerge)
  }

  function resize() {
    chartInstance?.resize()
  }

  function dispose() {
    if (chartInstance) {
      chartInstance.dispose()
      chartInstance = null
    }
  }

  function getInstance() {
    return chartInstance
  }

  const resizeObserver = new ResizeObserver(() => resize())

  watch(
    elRef,
    (el) => {
      if (el) {
        resizeObserver.observe(el)
        if (pendingOption) {
          initChart(pendingOption)
          pendingOption = null
        }
      }
    },
    { immediate: true },
  )

  onUnmounted(() => {
    resizeObserver.disconnect()
    dispose()
  })

  return { initChart, setOption, resize, dispose, getInstance }
}
