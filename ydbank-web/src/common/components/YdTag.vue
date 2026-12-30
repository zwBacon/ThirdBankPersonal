<script setup lang="ts">
import type { YdTagEmits, YdTagProps } from './types'

withDefaults(defineProps<YdTagProps>(), {
  text: '',
  type: 'default',
  size: 'default',
  closable: false,
  round: false,
})

const emit = defineEmits<YdTagEmits>()
</script>

<template>
  <span
    class="yd-tag"
    :class="[`yd-tag--${type}`, `yd-tag--${size}`, { 'is-round': round, 'is-closable': closable }]"
  >
    <slot>{{ text }}</slot>
    <button v-if="closable" type="button" class="yd-tag__close" aria-label="移除" @click="emit('close', $event)">×</button>
  </span>
</template>

<style scoped>
.yd-tag {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  height: 22px;
  padding: 0 8px;
  border: 1px solid var(--yd-border-light);
  border-radius: var(--yd-radius);
  background: var(--yd-bg-subtle);
  color: var(--yd-text-secondary);
  font-size: 12px;
  line-height: 1;
  white-space: nowrap;
}

.yd-tag.is-round {
  border-radius: 999px;
}

.yd-tag--small {
  height: 18px;
  padding: 0 6px;
  font-size: 11px;
}

.yd-tag--large {
  height: 26px;
  padding: 0 10px;
  font-size: 13px;
}

.yd-tag--primary {
  border-color: rgba(31, 111, 235, 0.3);
  background: rgba(31, 111, 235, 0.1);
  color: var(--yd-primary);
}

.yd-tag--success {
  border-color: rgba(18, 128, 92, 0.3);
  background: rgba(18, 128, 92, 0.1);
  color: var(--yd-success);
}

.yd-tag--warning {
  border-color: rgba(181, 71, 8, 0.3);
  background: rgba(181, 71, 8, 0.1);
  color: var(--yd-warning);
}

.yd-tag--danger {
  border-color: rgba(217, 45, 32, 0.3);
  background: rgba(217, 45, 32, 0.1);
  color: var(--yd-danger);
}

.yd-tag--info {
  border-color: rgba(71, 84, 103, 0.25);
  background: rgba(71, 84, 103, 0.08);
  color: var(--yd-info);
}

.yd-tag__close {
  border: none;
  background: transparent;
  color: inherit;
  font-size: 12px;
  line-height: 1;
  opacity: 0.7;
  cursor: pointer;
}

.yd-tag__close:hover {
  opacity: 1;
}
</style>
