<script setup lang="ts">
import { computed } from 'vue'
import type { YdProgressProps } from './types'

const props = withDefaults(defineProps<YdProgressProps>(), {
  percentage: 0,
  status: 'primary',
  showText: true,
  strokeWidth: 8,
  color: undefined,
})

const clamped = computed(() => Math.min(100, Math.max(0, props.percentage)))

const barColor = computed(() => {
  if (props.color) return props.color
  const map: Record<string, string> = {
    default: 'var(--yd-primary)',
    primary: 'var(--yd-primary)',
    success: 'var(--yd-success)',
    warning: 'var(--yd-warning)',
    danger: 'var(--yd-danger)',
    info: 'var(--yd-info)',
  }
  return map[props.status] ?? map.primary
})
</script>

<template>
  <div class="yd-progress" :class="`yd-progress--${status}`">
    <div class="yd-progress__track" :style="{ height: `${strokeWidth}px` }">
      <div
        class="yd-progress__bar"
        :style="{ width: `${clamped}%`, background: barColor }"
        role="progressbar"
        :aria-valuenow="clamped"
        aria-valuemin="0"
        aria-valuemax="100"
      />
    </div>
    <span v-if="showText" class="yd-progress__text">{{ clamped }}%</span>
  </div>
</template>

<style scoped>
.yd-progress {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
}

.yd-progress__track {
  flex: 1;
  overflow: hidden;
  border-radius: 999px;
  background: var(--yd-bg-subtle);
}

.yd-progress__bar {
  height: 100%;
  border-radius: 999px;
  transition: width var(--yd-transition);
}

.yd-progress__text {
  min-width: 40px;
  color: var(--yd-text-secondary);
  font-size: 12px;
  text-align: right;
}
</style>
