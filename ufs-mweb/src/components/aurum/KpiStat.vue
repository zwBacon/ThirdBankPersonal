<script setup lang="ts">
withDefaults(
  defineProps<{
    title: string
    value: string | number | null | undefined
    suffix?: string
    color?: string
    loading?: boolean
    error?: string
  }>(),
  {
    suffix: '',
    color: 'var(--text-primary)',
    loading: false,
    error: '',
  },
)
</script>

<template>
  <div class="kpi-stat-card">
    <div class="kpi-label">{{ title }}</div>
    <div v-if="loading" class="kpi-value kpi-loading">--</div>
    <div v-else-if="error" class="kpi-value kpi-error">加载失败</div>
    <div v-else class="kpi-value" :style="{ color }">
      {{ value ?? '-' }}<span v-if="suffix" class="kpi-suffix">{{ suffix }}</span>
    </div>
  </div>
</template>

<style scoped>
/* 方案 B §6 KPI 卡：bg-panel 面板 + 数字 primary + 标签 tertiary + 单位 secondary */
.kpi-stat-card {
  background: var(--bg-panel);
  border: 1px solid var(--border);
  border-radius: var(--radius-panel);
  padding: 16px 20px;
  display: flex;
  flex-direction: column;
  min-width: 0;
  transition:
    border-color var(--transition),
    box-shadow var(--transition);
}

/* 硬约束 2：hover 只加深 border + ring，不做位移、不做背景变白 */
.kpi-stat-card:hover {
  border-color: var(--border-strong);
  box-shadow: 0 0 0 1px var(--border-ring);
}

.kpi-label {
  font-size: 13px;
  color: var(--text-tertiary);
  margin-bottom: 8px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.kpi-value {
  font-size: 24px;
  font-weight: 600;
  line-height: 1.2;
  word-break: break-all;
  font-variant-numeric: tabular-nums;
}

.kpi-loading {
  color: var(--text-tertiary);
}

.kpi-error {
  color: var(--danger);
  font-size: 14px;
  font-weight: 500;
}

.kpi-suffix {
  font-size: 14px;
  font-weight: 400;
  margin-left: 4px;
  color: var(--text-secondary);
}

/* 打印：去边框色，回归纯文本 */
@media print {
  .kpi-stat-card {
    background: #fff !important;
    border-color: #ccc !important;
    box-shadow: none !important;
  }
}
</style>
