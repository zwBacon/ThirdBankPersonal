<script setup lang="ts">
withDefaults(
  defineProps<{
    label?: string
    required?: boolean
    error?: string
    hint?: string
  }>(),
  {
    label: '',
    required: false,
    error: '',
    hint: '',
  },
)
</script>

<template>
  <div style="display: flex; flex-direction: column; margin-bottom: 16px">
    <label v-if="label" style="font-size: 12px; font-weight: 600; color: var(--text-secondary); margin-bottom: 6px">
      {{ label }}<em v-if="required" style="color: var(--danger); font-style: normal; margin-left: 2px">*</em>
    </label>
    <slot />
    <span v-if="error" style="font-size: 10.5px; color: var(--danger); margin-top: 4px">{{ error }}</span>
    <span v-else-if="hint" style="font-size: 10.5px; color: var(--text-tertiary); margin-top: 4px">{{ hint }}</span>
  </div>
</template>
