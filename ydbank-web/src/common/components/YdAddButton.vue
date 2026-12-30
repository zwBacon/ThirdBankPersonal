<script setup lang="ts">
import type { YdAddButtonEmits, YdAddButtonProps } from './types'

withDefaults(defineProps<YdAddButtonProps>(), {
  text: '新增',
  disabled: false,
  loading: false,
  size: 'default',
  iconOnly: false,
})

const emit = defineEmits<YdAddButtonEmits>()
</script>

<template>
  <button
    type="button"
    class="yd-btn yd-btn--primary"
    :class="[size === 'small' ? 'yd-btn--sm' : '', size === 'large' ? 'yd-btn--lg' : '', { 'is-icon-only': iconOnly }]"
    :disabled="disabled || loading"
    :title="iconOnly ? text : undefined"
    @click="emit('click', $event)"
  >
    <span v-if="loading" class="yd-btn__spinner" aria-hidden="true" />
    <svg v-else viewBox="0 0 16 16" width="14" height="14" fill="none" aria-hidden="true">
      <path d="M8 3v10M3 8h10" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" />
    </svg>
    <span v-if="!iconOnly">{{ text }}</span>
  </button>
</template>

<style scoped>
.yd-btn__spinner {
  width: 12px;
  height: 12px;
  border: 2px solid rgba(255, 255, 255, 0.45);
  border-top-color: #ffffff;
  border-radius: 50%;
  animation: yd-btn-spin 0.7s linear infinite;
}

@keyframes yd-btn-spin {
  to {
    transform: rotate(360deg);
  }
}
</style>
