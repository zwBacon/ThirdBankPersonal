<script setup lang="ts">
import type { YdEditButtonEmits, YdEditButtonProps } from './types'

withDefaults(defineProps<YdEditButtonProps>(), {
  text: '修改',
  disabled: false,
  loading: false,
  size: 'default',
  iconOnly: false,
})

const emit = defineEmits<YdEditButtonEmits>()
</script>

<template>
  <button
    type="button"
    class="yd-btn"
    :class="[size === 'small' ? 'yd-btn--sm' : '', size === 'large' ? 'yd-btn--lg' : '', { 'is-icon-only': iconOnly }]"
    :disabled="disabled || loading"
    :title="iconOnly ? text : undefined"
    @click="emit('click', $event)"
  >
    <span v-if="loading" class="yd-btn__spinner" aria-hidden="true" />
    <svg v-else viewBox="0 0 16 16" width="14" height="14" fill="none" aria-hidden="true">
      <path
        d="M3 13h2.2l7-7-2.2-2.2-7 7V13zM10.4 3.2l2.2 2.2"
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
  border: 2px solid var(--yd-border);
  border-top-color: var(--yd-primary);
  border-radius: 50%;
  animation: yd-btn-spin 0.7s linear infinite;
}

@keyframes yd-btn-spin {
  to {
    transform: rotate(360deg);
  }
}
</style>
