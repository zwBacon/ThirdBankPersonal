<script setup lang="ts">
import type { AppError } from '@/types/api'

withDefaults(
  defineProps<{
    error: AppError | null
    retryText?: string
  }>(),
  {
    retryText: '重试',
  },
)

const emit = defineEmits<{
  (e: 'retry'): void
}>()
</script>

<template>
  <div style="
      padding: 48px 16px;
      text-align: center;
      display: flex;
      flex-direction: column;
      align-items: center;
      color: var(--danger);
    " role="alert">
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"
      stroke-linejoin="round" style="width: 40px; height: 40px; opacity: 0.6; margin-bottom: 12px" aria-hidden="true">
      <circle cx="12" cy="12" r="10" />
      <line x1="12" y1="8" x2="12" y2="12" />
      <line x1="12" y1="16" x2="12.01" y2="16" />
    </svg>
    <div style="font-size: 13px; font-weight: 600; color: var(--text-secondary)">加载失败</div>
    <div style="font-size: 11.5px; color: var(--text-tertiary); margin-top: 4px; max-width: 400px">
      {{ error?.message || '未知错误' }}
    </div>
    <button class="au-btn-ghost small" style="margin-top: 16px" @click="emit('retry')">
      {{ retryText }}
    </button>
  </div>
</template>
