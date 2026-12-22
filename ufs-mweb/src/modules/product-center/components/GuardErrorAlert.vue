<script setup lang="ts">
// 阻断原因展示：只渲染后端返回的 messages，不在前端拼接文案
import type { BlockingReason, GuardError } from '@/modules/product-center/types/v2'

interface Props {
  errors: Array<GuardError | BlockingReason>
  title?: string
  /** compact：列表页行内提示 */
  compact?: boolean
}

withDefaults(defineProps<Props>(), {
  title: '阻断原因',
  compact: false,
})
</script>

<template>
  <div v-if="errors.length" class="guard-alert" :class="{ 'guard-alert--compact': compact }" role="alert">
    <div class="guard-alert__title">{{ title }}</div>
    <ul class="guard-alert__list">
      <li v-for="(e, i) in errors" :key="`${e.code}-${e.field ?? ''}-${i}`">
        <span class="guard-alert__code">{{ e.code }}</span>
        <span v-if="e.field" class="guard-alert__field">{{ e.field }}</span>
        <span>{{ e.message }}</span>
      </li>
    </ul>
  </div>
</template>

<style scoped>
.guard-alert {
  padding: 8px 10px;
  background: var(--warning-soft, #fff7e6);
  border: 1px solid var(--warning-border, #ffd591);
  border-radius: 4px;
  font-size: 13px;
}

.guard-alert--compact {
  padding: 4px 8px;
  font-size: 12px;
}

.guard-alert__title {
  font-weight: 600;
  margin-bottom: 4px;
}

.guard-alert__list {
  margin: 0;
  padding-left: 16px;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.guard-alert__code {
  color: var(--text-tertiary);
  margin-right: 6px;
}

.guard-alert__field {
  color: var(--text-tertiary);
  margin-right: 6px;
}
</style>
