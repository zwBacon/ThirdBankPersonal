<script setup lang="ts">
import { computed } from 'vue'

export type StatusTheme = 'success' | 'warning' | 'danger' | 'info' | 'default'

const props = withDefaults(
  defineProps<{
    theme: StatusTheme
  }>(),
  {
    theme: 'default',
  },
)

const cls = computed(() => `tag-${props.theme}`)
</script>

<template>
  <span class="status-tag" :class="cls">
    <slot />
  </span>
</template>

<style scoped>
/* 方案 B §6 统一化：bg=rgba(color,0.10) + text=color + 1px rgba(color,0.20)
   5 语义色全部从 token 取，不允许组件自定义色 */
.status-tag {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 12px;
  line-height: 1.6;
  font-weight: 500;
  white-space: nowrap;
  border: 1px solid transparent;
}

.tag-success {
  background: var(--success-soft);
  color: var(--success);
  border-color: rgba(46, 125, 50, 0.2);
}

.tag-warning {
  background: var(--warning-soft);
  color: var(--warning);
  border-color: rgba(183, 110, 0, 0.2);
}

.tag-danger {
  background: var(--danger-soft);
  color: var(--danger);
  border-color: rgba(198, 40, 40, 0.2);
}

.tag-default {
  background: var(--bg-subtle);
  color: var(--text-tertiary);
  border-color: var(--border);
}

.tag-info {
  background: var(--info-soft);
  color: var(--info);
  border-color: rgba(21, 101, 192, 0.2);
}

/* 打印：语义色压成白底黑字 + 边框，保证审计 PDF 可读 */
@media print {
  .status-tag {
    background: #fff !important;
    color: #000 !important;
    border-color: #999 !important;
  }
}
</style>
