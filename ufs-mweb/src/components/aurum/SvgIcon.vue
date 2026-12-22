<script setup lang="ts">
import { computed, ref, watch } from 'vue'

interface Props {
  icon?: string
  size?: number | string
  strokeWidth?: number
  viewBox?: string
}

const props = withDefaults(defineProps<Props>(), {
  size: 13,
  strokeWidth: 1.6,
  viewBox: '0 0 24 24',
})

const hostRef = ref<HTMLSpanElement | null>(null)

function extractInner(icon?: string): string {
  const s = icon ?? ''
  if (!s) return ''
  const m = s.match(/<svg[^>]*>([\s\S]*)<\/svg>/i)
  return m ? m[1] : s
}

function render() {
  const host = hostRef.value
  if (!host) return

  const inner = extractInner(props.icon)
  if (!inner) {
    host.innerHTML = ''
    return
  }

  host.innerHTML =
    `<svg xmlns="http://www.w3.org/2000/svg" ` +
    `viewBox="${props.viewBox}" ` +
    `fill="none" stroke="currentColor" ` +
    `stroke-width="${props.strokeWidth}" ` +
    `stroke-linecap="round" stroke-linejoin="round" ` +
    `style="width:100%; height:100%; display:block;">` +   // ← 保留尺寸内联,删掉红色
    `${inner}` +
    `</svg>`
}

// 依赖 hostRef + icon,post flush 确保 span 已挂载、DOM 已更新
watch(
  () => [props.icon, props.viewBox, props.strokeWidth, hostRef.value] as const,
  render,
  { flush: 'post', immediate: true },
)

const sizeStyle = computed(() =>
  typeof props.size === 'number' ? `${props.size}px` : props.size,
)
</script>

<template>
  <!-- 去掉 v-if,span 常驻;内部为空时不会渲染出图形 -->
  <span ref="hostRef" class="svg-icon" :style="{ width: sizeStyle, height: sizeStyle }" />
</template>

<style scoped>
.svg-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  vertical-align: middle;
  color: inherit;
  /* 原来是 currentColor,那个值在 color 属性上无效,改为 inherit */
}

.svg-icon :deep(svg) {
  width: 100%;
  height: 100%;
  display: block;
}
</style>
