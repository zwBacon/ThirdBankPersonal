<script setup lang="ts">
import { computed } from 'vue'
import type { YdTextareaEmits, YdTextareaProps } from './types'

const props = withDefaults(defineProps<YdTextareaProps>(), {
  modelValue: '',
  placeholder: '',
  rows: 3,
  maxlength: undefined,
  disabled: false,
  showCount: false,
  resize: 'vertical',
  size: 'default',
})

const emit = defineEmits<YdTextareaEmits>()

const count = computed(() => (props.modelValue ? props.modelValue.length : 0))

function handleInput(event: Event) {
  const value = (event.target as HTMLTextAreaElement).value
  emit('update:modelValue', value)
  emit('change', value)
}
</script>

<template>
  <span class="yd-textarea">
    <textarea
      class="yd-control yd-textarea__native"
      :class="`yd-control--${size}`"
      :value="modelValue"
      :rows="rows"
      :maxlength="maxlength"
      :placeholder="placeholder"
      :disabled="disabled"
      :style="{ resize }"
      @input="handleInput"
      @focus="emit('focus', $event)"
      @blur="emit('blur', $event)"
    />
    <span v-if="showCount" class="yd-textarea__count">
      {{ count }}<template v-if="maxlength"> / {{ maxlength }}</template>
    </span>
  </span>
</template>

<style scoped>
.yd-textarea {
  position: relative;
  display: flex;
  width: 100%;
}

.yd-textarea__native {
  height: auto;
  min-height: 72px;
  padding: 8px 10px;
  line-height: 1.6;
}

.yd-textarea__count {
  position: absolute;
  right: 10px;
  bottom: 6px;
  color: var(--yd-text-tertiary);
  font-size: 12px;
  pointer-events: none;
}
</style>
