<script setup lang="ts">
// [新增] FieldType=array（FEATURE_CONFIG_CONTRACT v1.0.2 §1）
// 约束：不允许嵌套 array（由契约保证）；子字段类型仅支持简单输入
//       （text / textarea / amount / rate / percent / integer / date / datetime / select / radio / switch）
// 复杂子字段（file/image/richtext/array）由契约保证不会出现在 items 中
import { computed, nextTick, ref } from 'vue'
import type { ProductFieldConfig } from '@/modules/product-center/types/feature-config'
import TextInput from './TextInput.vue'
import TextareaInput from './TextareaInput.vue'
import IntegerInput from './IntegerInput.vue'
import RateInput from './RateInput.vue'
import PercentInput from './PercentInput.vue'
import DatePicker from '@/components/DatePicker.vue'
import DateTimePicker from './DateTimePicker.vue'
import DictSelect from '@/components/DictSelect.vue'
import RadioGroup from './RadioGroup.vue'
import SwitchInput from './SwitchInput.vue'
import AmountInput from '@/components/AmountInput.vue'

interface Props {
  modelValue?: Record<string, unknown>[]
  items: ProductFieldConfig[]
  rowKey?: string
  minItems?: number
  maxItems?: number
  disabled?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  modelValue: () => [],
  rowKey: 'id',
  minItems: 0,
  maxItems: 100,
  disabled: false,
})

const emit = defineEmits<{
  (e: 'update:modelValue', v: Record<string, unknown>[]): void
}>()

const wrapper = ref<HTMLElement | null>(null)

const canAdd = computed(() => !props.disabled && props.modelValue.length < props.maxItems)
const canRemove = computed(() => !props.disabled && props.modelValue.length > props.minItems)

function genRowKey(): string {
  return `row-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`
}

function addRow() {
  if (!canAdd.value) return
  const row: Record<string, unknown> = {}
  for (const it of props.items) {
    row[it.key] = it.defaultValue ?? ''
  }
  row[props.rowKey] = genRowKey()
  emit('update:modelValue', [...props.modelValue, row])
  nextTick(() => {
    const el = wrapper.value?.querySelector<HTMLElement>('[data-row-last]')
    el?.scrollIntoView({ behavior: 'smooth', block: 'nearest' })
  })
}

function removeRow(idx: number) {
  if (!canRemove.value) return
  const next = props.modelValue.slice()
  next.splice(idx, 1)
  emit('update:modelValue', next)
}

function updateCell(idx: number, key: string, val: unknown) {
  const next = props.modelValue.slice()
  next[idx] = { ...next[idx], [key]: val }
  emit('update:modelValue', next)
}

function cellStr(row: Record<string, unknown> | undefined, key: string): string {
  const v = row?.[key]
  return v == null ? '' : String(v)
}

function getColSpan(): number {
  return props.items.length + 1
}
</script>

<template>
  <div ref="wrapper" class="au-array" :class="{ 'is-disabled': disabled }">
    <div v-if="modelValue.length === 0" class="au-array__empty">
      <span>暂无数据，点击下方按钮添加</span>
    </div>

    <div v-else class="au-array__table-wrap">
      <table class="au-array__table">
        <thead>
          <tr>
            <th v-for="it in items" :key="it.key" :style="{ minWidth: `${(it.span ?? 1) * 120}px` }">
              {{ it.label }}<em v-if="it.required" class="au-array__required">*</em>
            </th>
            <th class="au-array__op-col">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="(row, idx) in modelValue" :key="cellStr(row, rowKey) || idx"
            :data-row-last="idx === modelValue.length - 1 ? '' : undefined">
            <td v-for="it in items" :key="it.key">
              <TextInput v-if="it.type === 'text'" :model-value="cellStr(row, it.key)" :placeholder="it.placeholder"
                :max-length="it.rules?.find((r) => r.maxLength)?.maxLength" :disabled="disabled"
                @update:model-value="(v: string) => updateCell(idx, it.key, v)" />
              <TextareaInput v-else-if="it.type === 'textarea'" :model-value="cellStr(row, it.key)"
                :placeholder="it.placeholder" :rows="2" :disabled="disabled"
                @update:model-value="(v: string) => updateCell(idx, it.key, v)" />
              <AmountInput v-else-if="it.type === 'amount'" :model-value="cellStr(row, it.key)"
                :precision="it.precision ?? 2" :disabled="disabled"
                @update:model-value="(v: string) => updateCell(idx, it.key, v)" />
              <RateInput v-else-if="it.type === 'rate'" :model-value="cellStr(row, it.key)"
                :precision="it.precision ?? 4" :disabled="disabled"
                @update:model-value="(v: string) => updateCell(idx, it.key, v)" />
              <PercentInput v-else-if="it.type === 'percent'" :model-value="cellStr(row, it.key)"
                :precision="it.precision ?? 2" :disabled="disabled"
                @update:model-value="(v: string) => updateCell(idx, it.key, v)" />
              <IntegerInput v-else-if="it.type === 'integer'" :model-value="cellStr(row, it.key)" :disabled="disabled"
                @update:model-value="(v: string) => updateCell(idx, it.key, v)" />
              <DatePicker v-else-if="it.type === 'date'" :model-value="cellStr(row, it.key)" :disabled="disabled"
                @update:model-value="(v: string) => updateCell(idx, it.key, v)" />
              <DateTimePicker v-else-if="it.type === 'datetime'" :model-value="cellStr(row, it.key)"
                :disabled="disabled" @update:model-value="(v: string) => updateCell(idx, it.key, v)" />
              <DictSelect v-else-if="it.type === 'select'" :model-value="cellStr(row, it.key)"
                :dict-code="it.dictCode || ''" :placeholder="it.placeholder" :disabled="disabled"
                @update:model-value="(v: string) => updateCell(idx, it.key, v)" />
              <RadioGroup v-else-if="it.type === 'radio'" :model-value="cellStr(row, it.key)"
                :dict-code="it.dictCode || ''" direction="horizontal" :disabled="disabled"
                @update:model-value="(v: string) => updateCell(idx, it.key, v)" />
              <SwitchInput v-else-if="it.type === 'switch'"
                :model-value="(cellStr(row, it.key) as 'TRUE' | 'FALSE') || 'FALSE'" :disabled="disabled"
                @update:model-value="(v: 'TRUE' | 'FALSE') => updateCell(idx, it.key, v)" />
              <span v-else class="au-array__unsupported">不支持的类型：{{ it.type }}</span>
            </td>
            <td class="au-array__op-col">
              <button class="au-array__del" type="button" :disabled="!canRemove" @click="removeRow(idx)">
                删除
              </button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <div class="au-array__footer">
      <button class="au-array__add" type="button" :disabled="!canAdd" @click="addRow">
        + 添加一行
      </button>
      <span class="au-array__hint">
        共 {{ modelValue.length }} 条（{{ minItems }} ~ {{ maxItems }}）
      </span>
    </div>
  </div>
</template>

<style scoped>
.au-array {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.au-array.is-disabled {
  opacity: 0.7;
}

.au-array__empty {
  padding: 24px;
  text-align: center;
  font-size: 12px;
  color: var(--text-tertiary, #8a8699);
  background: var(--bg-subtle, rgba(124, 92, 220, 0.03));
  border: 1px dashed var(--border, rgba(124, 92, 220, 0.16));
  border-radius: var(--radius-input, 7px);
}

.au-array__table-wrap {
  overflow-x: auto;
  border: 1px solid var(--border, rgba(124, 92, 220, 0.16));
  border-radius: var(--radius-input, 7px);
  background: var(--bg-panel, #fff);
}

.au-array__table {
  width: 100%;
  border-collapse: collapse;
  font-size: 13px;
}

.au-array__table th {
  text-align: left;
  padding: 10px 12px;
  font-size: 11px;
  font-weight: 600;
  color: var(--text-tertiary, #8a8699);
  background: var(--bg-subtle, rgba(124, 92, 220, 0.03));
  border-bottom: 1px solid var(--border, rgba(124, 92, 220, 0.16));
  white-space: nowrap;
}

.au-array__table td {
  padding: 8px 12px;
  border-bottom: 1px solid var(--border, rgba(124, 92, 220, 0.08));
  vertical-align: middle;
}

.au-array__table tbody tr:last-child td {
  border-bottom: none;
}

.au-array__required {
  color: #dc2626;
  font-style: normal;
  margin-left: 2px;
}

.au-array__op-col {
  width: 60px;
  text-align: center;
}

.au-array__del {
  padding: 0 8px;
  font-size: 12px;
  color: #dc2626;
  background: none;
  border: none;
  cursor: pointer;
}

.au-array__del:disabled {
  opacity: 0.35;
  cursor: not-allowed;
}

.au-array__footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.au-array__add {
  height: 32px;
  padding: 0 14px;
  font-size: 12px;
  font-weight: 500;
  color: var(--primary, #6c5ce7);
  background: var(--primary-soft, rgba(108, 92, 231, 0.08));
  border: 1px dashed var(--primary, #6c5ce7);
  border-radius: 6px;
  cursor: pointer;
  transition: background 0.15s;
}

.au-array__add:hover:not(:disabled) {
  background: rgba(108, 92, 231, 0.15);
}

.au-array__add:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

.au-array__hint {
  font-size: 11px;
  color: var(--text-tertiary, #8a8699);
}

.au-array__unsupported {
  font-size: 12px;
  color: #dc2626;
}
</style>
