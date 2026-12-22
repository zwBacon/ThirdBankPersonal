<script setup lang="ts">
withDefaults(
  defineProps<{
    title?: string
    description?: string
  }>(),
  {
    title: '暂无数据',
    description: '',
  },
)
</script>

<template>
  <div style="
      padding: 48px 16px;
      text-align: center;
      display: flex;
      flex-direction: column;
      align-items: center;
      color: var(--text-tertiary);
    ">
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"
      stroke-linejoin="round" style="width: 40px; height: 40px; opacity: 0.4; margin-bottom: 12px" aria-hidden="true">
      <path d="M21 8l-9-5-9 5v8l9 5 9-5V8z" />
      <path d="M3 8l9 5 9-5" />
    </svg>
    <div style="font-size: 13px; font-weight: 600; color: var(--text-secondary)">{{ title }}</div>
    <div v-if="description" style="font-size: 11.5px; color: var(--text-tertiary); margin-top: 4px">
      {{ description }}
    </div>
    <slot />
  </div>
</template>
