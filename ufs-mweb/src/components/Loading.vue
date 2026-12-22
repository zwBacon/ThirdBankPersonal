<script setup lang="ts">
withDefaults(
  defineProps<{
    visible?: boolean
    text?: string
    /** fullscreen=true 时铺满父容器，inline 时只做局部 loading */
    fullscreen?: boolean
  }>(),
  {
    visible: true,
    text: '加载中…',
    fullscreen: false,
  },
)
</script>

<template>
  <div v-if="visible" :style="{
    display: 'flex',
    flexDirection: 'column',
    alignItems: 'center',
    justifyContent: 'center',
    gap: '12px',
    padding: fullscreen ? '0' : '32px 16px',
    minHeight: fullscreen ? '200px' : undefined,
    color: 'var(--text-tertiary)',
    fontSize: '12px',
    fontWeight: 500,
  }" role="status" aria-live="polite">
    <span class="loading-spinner" aria-hidden="true"></span>
    <span v-if="text">{{ text }}</span>
  </div>
</template>

<style scoped>
.loading-spinner {
  width: 18px;
  height: 18px;
  border: 2px solid var(--border);
  border-top-color: var(--primary);
  border-radius: 50%;
  animation: loading-spin 0.7s linear infinite;
}

@keyframes loading-spin {
  to {
    transform: rotate(360deg);
  }
}

@media print {
  .loading-spinner {
    display: none !important;
  }
}
</style>
