<script setup lang="ts">
import { ref, watch } from 'vue'
import type { TimeRange, YdTimeRangePickerEmits, YdTimeRangePickerProps } from './types'

const props = withDefaults(defineProps<YdTimeRangePickerProps>(), {
  modelValue: null,
  startPlaceholder: '开始时间',
  endPlaceholder: '结束时间',
  disabled: false,
  clearable: false,
  size: 'default',
})

const emit = defineEmits<YdTimeRangePickerEmits>()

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
  const value: TimeRange | null = start.value && end.value ? [start.value, end.value] : null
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
  <span class="yd-time-range">
    <input
      class="yd-control"
      :class="`yd-control--${size}`"
      type="time"
      :value="start"
      :max="end"
      :placeholder="startPlaceholder"
      :disabled="disabled"
      @change="start = ($event.target as HTMLInputElement).value; apply()"
    />
    <span class="yd-time-range__sep">至</span>
    <input
      class="yd-control"
      :class="`yd-control--${size}`"
      type="time"
      :value="end"
      :min="start"
      :placeholder="endPlaceholder"
      :disabled="disabled"
      @change="end = ($event.target as HTMLInputElement).value; apply()"
    />
    <button
      v-if="clearable && (start || end) && !disabled"
      type="button"
      class="yd-time-range__clear"
      aria-label="清空"
      @click="clear"
    >
      ×
    </button>
  </span>
</template>

<style scoped>
.yd-time-range {
  position: relative;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  width: 100%;
}

.yd-time-range__sep {
  flex: none;
  color: var(--yd-text-tertiary);
  font-size: 12px;
}

.yd-time-range__clear {
  border: none;
  background: transparent;
  color: var(--yd-text-tertiary);
  font-size: 14px;
  line-height: 1;
  cursor: pointer;
}

.yd-time-range__clear:hover {
  color: var(--yd-danger);
}
</style>
