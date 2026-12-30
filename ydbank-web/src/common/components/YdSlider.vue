<script setup lang="ts">
import type { YdSliderEmits, YdSliderProps } from './types'

const props = withDefaults(defineProps<YdSliderProps>(), {
  modelValue: 0,
  min: 0,
  max: 100,
  step: 1,
  disabled: false,
  showTooltip: true,
})

const emit = defineEmits<YdSliderEmits>()

function handleInput(event: Event) {
  const value = Number((event.target as HTMLInputElement).value)
  emit('update:modelValue', value)
  emit('change', value)
}
</script>

<template>
  <span class="yd-slider" :class="{ 'is-disabled': disabled }">
    <input
      class="yd-slider__input"
      type="range"
      :value="modelValue"
      :min="min"
      :max="max"
      :step="step"
      :disabled="disabled"
      @input="handleInput"
    />
    <span v-if="showTooltip" class="yd-slider__value">{{ modelValue }}</span>
  </span>
</template>

<style scoped>
.yd-slider {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  width: 100%;
}

.yd-slider__input {
  flex: 1;
  accent-color: var(--yd-primary);
  cursor: pointer;
}

.yd-slider__input:disabled {
  cursor: not-allowed;
  opacity: 0.6;
}

.yd-slider__value {
  min-width: 32px;
  color: var(--yd-text-secondary);
  font-size: 12px;
  text-align: right;
}
</style>
