<script setup lang="ts">
import type { StepItem, StepStatus, YdStepsEmits, YdStepsProps } from './types'

const props = withDefaults(defineProps<YdStepsProps>(), {
  active: 0,
  steps: () => [],
  status: 'process',
  direction: 'horizontal',
  clickable: false,
})

const emit = defineEmits<YdStepsEmits>()

function statusOf(index: number, step: StepItem): StepStatus {
  if (step.status) return step.status
  if (index < props.active) return 'finish'
  if (index === props.active) return props.status
  return 'wait'
}

function handleClick(index: number) {
  if (!props.clickable) return
  emit('change', index)
}
</script>

<template>
  <ol class="yd-steps" :class="`yd-steps--${direction}`">
    <li
      v-for="(step, index) in steps"
      :key="`${step.title}-${index}`"
      class="yd-steps__item"
      :class="[`is-${statusOf(index, step)}`, { 'is-clickable': clickable }]"
      @click="handleClick(index)"
    >
      <span class="yd-steps__index">
        <template v-if="statusOf(index, step) === 'finish'">✓</template>
        <template v-else-if="statusOf(index, step) === 'error'">!</template>
        <template v-else>{{ index + 1 }}</template>
      </span>
      <span class="yd-steps__content">
        <span class="yd-steps__title">{{ step.title }}</span>
        <span v-if="step.description" class="yd-steps__desc">{{ step.description }}</span>
      </span>
      <span v-if="index < steps.length - 1" class="yd-steps__line" aria-hidden="true" />
    </li>
  </ol>
</template>

<style scoped>
.yd-steps {
  display: flex;
  margin: 0;
  padding: 0;
  list-style: none;
}

.yd-steps--vertical {
  flex-direction: column;
  gap: 16px;
}

.yd-steps__item {
  position: relative;
  display: flex;
  flex: 1;
  align-items: flex-start;
  gap: 8px;
  min-width: 0;
}

.yd-steps--vertical .yd-steps__item {
  flex: none;
}

.yd-steps__index {
  display: inline-flex;
  flex: none;
  align-items: center;
  justify-content: center;
  width: 22px;
  height: 22px;
  border: 1px solid var(--yd-border);
  border-radius: 50%;
  background: var(--yd-bg-panel);
  color: var(--yd-text-tertiary);
  font-size: 12px;
}

.yd-steps__content {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding-right: 12px;
}

.yd-steps__title {
  color: var(--yd-text-primary);
  font-size: 13px;
}

.yd-steps__desc {
  color: var(--yd-text-tertiary);
  font-size: 12px;
}

.yd-steps__line {
  position: absolute;
  top: 11px;
  left: 24px;
  right: 0;
  height: 1px;
  margin-left: 26px;
  background: var(--yd-border-light);
}

.yd-steps--vertical .yd-steps__line {
  display: none;
}

.yd-steps__item.is-process .yd-steps__index {
  border-color: var(--yd-primary);
  color: var(--yd-primary);
}

.yd-steps__item.is-finish .yd-steps__index {
  border-color: var(--yd-success);
  background: var(--yd-success);
  color: var(--yd-text-inverse);
}

.yd-steps__item.is-error .yd-steps__index {
  border-color: var(--yd-danger);
  background: var(--yd-danger);
  color: var(--yd-text-inverse);
}

.yd-steps__item.is-clickable {
  cursor: pointer;
}

.yd-steps__item.is-clickable:hover .yd-steps__title {
  color: var(--yd-primary);
}
</style>
