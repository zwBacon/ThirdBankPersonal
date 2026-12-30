<script setup lang="ts">
import type { YdEmptyProps } from './types'

withDefaults(defineProps<YdEmptyProps>(), {
  description: '暂无数据',
  size: 'default',
})
</script>

<template>
  <div class="yd-empty" :class="`yd-empty--${size}`">
    <svg class="yd-empty__image" viewBox="0 0 64 48" fill="none" aria-hidden="true">
      <rect x="8" y="10" width="48" height="30" rx="3" stroke="currentColor" stroke-width="1.5" />
      <path d="M8 18h48" stroke="currentColor" stroke-width="1.5" />
      <path d="M22 28h20" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" />
    </svg>
    <p class="yd-empty__description">{{ description }}</p>
    <slot />
  </div>
</template>

<style scoped>
.yd-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 32px 16px;
  color: var(--yd-text-tertiary);
}

.yd-empty__image {
  width: 64px;
  height: 48px;
  color: var(--yd-border);
}

.yd-empty__description {
  font-size: 12px;
}

.yd-empty--small {
  padding: 16px 8px;
}

.yd-empty--small .yd-empty__image {
  width: 40px;
  height: 30px;
}

.yd-empty--large {
  padding: 48px 24px;
}

.yd-empty--large .yd-empty__image {
  width: 96px;
  height: 72px;
}
</style>
