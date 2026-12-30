<script setup lang="ts">
import type { YdDeleteButtonEmits, YdDeleteButtonProps } from './types'

withDefaults(defineProps<YdDeleteButtonProps>(), {
  text: '删除',
  disabled: false,
  loading: false,
  size: 'default',
  iconOnly: false,
})

const emit = defineEmits<YdDeleteButtonEmits>()
</script>

<template>
  <button
    type="button"
    class="yd-btn yd-btn--danger"
    :class="[size === 'small' ? 'yd-btn--sm' : '', size === 'large' ? 'yd-btn--lg' : '', { 'is-icon-only': iconOnly }]"
    :disabled="disabled || loading"
    :title="iconOnly ? text : undefined"
    @click="emit('click', $event)"
  >
    <span v-if="loading" class="yd-btn__spinner" aria-hidden="true" />
    <svg v-else viewBox="0 0 16 16" width="14" height="14" fill="none" aria-hidden="true">
      <path
        d="M3 4h10M6 4V2.8h4V4M4.6 4l.6 9h5.6l.6-9M6.6 6.6v4.2M9.4 6.6v4.2"
        stroke="currentColor"
        stroke-width="1.4"
        stroke-linecap="round"
        stroke-linejoin="round"
      />
    </svg>
    <span v-if="!iconOnly">{{ text }}</span>
  </button>
</template>

<style scoped>
.yd-btn__spinner {
  width: 12px;
  height: 12px;
  border: 2px solid rgba(217, 45, 32, 0.3);
  border-top-color: var(--yd-danger);
  border-radius: 50%;
  animation: yd-btn-spin 0.7s linear infinite;
}

@keyframes yd-btn-spin {
  to {
    transform: rotate(360deg);
  }
}
</style>
