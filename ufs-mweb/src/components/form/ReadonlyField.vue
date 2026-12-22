<script setup lang="ts">
// [新增] FieldType=readonly（FEATURE_CONFIG_CONTRACT v1.0.2 §1）
// v2.5.1：支持 dictCode —— 有值时用字典把 code 转成 label（如 DEPOSIT → 存款）
import { computed } from 'vue'
import { formatAmount, formatDateTime, formatRate } from '@/utils/format'
import { useDict } from '@/composables/useDict'

export type ReadonlyFormat = 'datetime' | 'amount' | 'rate' | 'boolean'

interface Props {
  modelValue?: string | number | null
  format?: ReadonlyFormat
  /** 字典编码：有值时优先用它把 code 转成 label */
  dictCode?: string
}

const props = withDefaults(defineProps<Props>(), {
  modelValue: '',
  format: undefined,
  dictCode: undefined,
})

// dictCode 固定不变，直接传字符串即可；空字符串时 useDict 内部 no-op
const { labelOf } = useDict(props.dictCode ?? '')

const display = computed<string>(() => {
  const v = props.modelValue
  if (v == null || v === '') return '-'

  // 1) format 优先（结构化格式）
  switch (props.format) {
    case 'datetime':
      return formatDateTime(String(v))
    case 'amount':
      return formatAmount(String(v))
    case 'rate':
      return formatRate(String(v))
    case 'boolean':
      return String(v) === 'TRUE' || String(v) === 'true' ? '是' : '否'
    default:
      break
  }

  // 2) dictCode 翻译
  if (props.dictCode) {
    return labelOf(String(v))
  }

  // 3) 原样
  return String(v)
})
</script>

<template>
  <div class="au-readonly">
    <span class="au-readonly__value">{{ display }}</span>
  </div>
</template>

<style scoped>
.au-readonly {
  display: flex;
  align-items: center;
  height: 36px;
  padding: 0 12px;
  background: var(--bg-subtle, rgba(124, 92, 220, 0.03));
  border: 1px dashed var(--border, rgba(124, 92, 220, 0.16));
  border-radius: var(--radius-input, 7px);
}

.au-readonly__value {
  font-size: 13.5px;
  color: var(--text-primary, #23202e);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
</style>
