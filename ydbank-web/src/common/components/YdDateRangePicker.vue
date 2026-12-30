<script setup lang="ts">
import { ref, watch } from 'vue'
import type { DateRange, YdDateRangePickerEmits, YdDateRangePickerProps } from './types'

const props = withDefaults(defineProps<YdDateRangePickerProps>(), {
  modelValue: null,
  startPlaceholder: '开始日期',
  endPlaceholder: '结束日期',
  min: undefined,
  max: undefined,
  disabled: false,
  clearable: false,
  size: 'default',
})

const emit = defineEmits<YdDateRangePickerEmits>()

const start = ref('')
const end = ref('')

watch(
  () => props.modelValue,
  (value) => {
    start.value = value?.[0] ?? ''
    end.value = value?.[1] ?? ''
  },
  { immediate: true },
)

function apply() {
  const value: DateRange | null = start.value && end.value ? [start.value, end.value] : null
  emit('update:modelValue', value)
  emit('change', value)
}

function clear() {
  start.value = ''
  end.value = ''
  emit('update:modelValue', null)
  emit('change', null)
  emit('clear')
}
</script>

<template>
  <span class="yd-date-range">
    <input
      class="yd-control"
      :class="`yd-control--${size}`"
      type="date"
      :value="start"
      :min="min"
      :max="end || max"
      :placeholder="startPlaceholder"
      :disabled="disabled"
      @change="start = ($event.target as HTMLInputElement).value; apply()"
    />
    <span class="yd-date-range__sep">至</span>
    <input
      class="yd-control"
      :class="`yd-control--${size}`"
      type="date"
      :value="end"
      :min="start || min"
      :max="max"
      :placeholder="endPlaceholder"
      :disabled="disabled"
      @change="end = ($event.target as HTMLInputElement).value; apply()"
    />
    <button
      v-if="clearable && (start || end) && !disabled"
      type="button"
      class="yd-date-range__clear"
      aria-label="清空"
      @click="clear"
    >
      ×
    </button>
  </span>
</template>

<style scoped>
.yd-date-range {
  position: relative;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  width: 100%;
}

.yd-date-range__sep {
  flex: none;
  color: var(--yd-text-tertiary);
  font-size: 12px;
}

.yd-date-range__clear {
  border: none;
  background: transparent;
  color: var(--yd-text-tertiary);
  font-size: 14px;
  line-height: 1;
  cursor: pointer;
}

.yd-date-range__clear:hover {
  color: var(--yd-danger);
}
</style>
