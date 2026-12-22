<script setup lang="ts">
// [新增] 契约要求 · P3 步骤条（PAGE_SPEC P3 五步向导）
interface Step {
  key: string
  label: string
  description?: string
}

interface Props {
  steps: Step[]
  current: number
  clickable?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  clickable: true,
})

const emit = defineEmits<{
  (e: 'change', index: number): void
}>()

function go(index: number) {
  if (!props.clickable) return
  if (index === props.current) return
  emit('change', index)
}
</script>

<template>
  <nav class="au-stepbar" aria-label="步骤条">
    <button v-for="(step, i) in steps" :key="step.key" class="au-stepbar__item" :class="{
      'is-active': i === current,
      'is-done': i < current,
      'is-clickable': clickable,
    }" type="button" :disabled="!clickable" @click="go(i)">
      <span class="au-stepbar__num">
        <svg v-if="i < current" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3"
          stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
          <path d="M5 12l4.5 4.5L19 7" />
        </svg>
        <template v-else>{{ i + 1 }}</template>
      </span>
      <span class="au-stepbar__text">
        <span class="au-stepbar__label">{{ step.label }}</span>
        <span v-if="step.description" class="au-stepbar__desc">{{ step.description }}</span>
      </span>
      <span v-if="i < steps.length - 1" class="au-stepbar__line" aria-hidden="true"></span>
    </button>
  </nav>
</template>

<style scoped>
.au-stepbar {
  display: flex;
  flex-direction: row;
  /* ✅ 强制横向 */
  flex-wrap: nowrap;
  /* ✅ 不换行 */
  align-items: center;
  width: 100%;
  /* ✅ 撑满父容器 */
  gap: 0;
  padding-bottom: 18px;
  border-bottom: 1px solid var(--border, rgba(124, 92, 220, 0.12));
  margin-bottom: 20px;
  overflow-x: auto;
}

.au-stepbar__item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 6px 12px;
  background: none;
  border: none;
  border-radius: 8px;
  cursor: default;
  transition: background 0.2s;
  flex: 1 1 0;
  /* ✅ 均分宽度，不挤在一起 */
  min-width: 0;
  justify-content: center;
  font-family: inherit;
}

.au-stepbar__item.is-clickable {
  cursor: pointer;
}

.au-stepbar__item.is-clickable:hover {
  background: rgba(108, 92, 231, 0.06);
}

.au-stepbar__num {
  width: 26px;
  height: 26px;
  border-radius: 8px;
  display: grid;
  place-items: center;
  font-size: 12px;
  font-weight: 700;
  background: var(--bg-subtle, #f0ecf8);
  color: var(--text-tertiary, #b8b2c7);
  flex-shrink: 0;
  transition: all 0.2s;
}

.au-stepbar__num svg {
  width: 13px;
  height: 13px;
}

.au-stepbar__item.is-active .au-stepbar__num {
  background: var(--primary, #6c5ce7);
  color: #fff;
}

.au-stepbar__item.is-done .au-stepbar__num {
  background: var(--success-soft, #e8f5ef);
  color: var(--success, #239b75);
}

.au-stepbar__text {
  display: flex;
  flex-direction: column;
  gap: 1px;
  text-align: left;
}

.au-stepbar__label {
  font-size: 12px;
  font-weight: 600;
  color: var(--text-tertiary, #b8b2c7);
  line-height: 1.2;
}

.au-stepbar__desc {
  font-size: 10px;
  color: var(--text-tertiary, #b8b2c7);
  line-height: 1.2;
  opacity: 0.75;
}

.au-stepbar__item.is-active .au-stepbar__label {
  color: var(--text-primary, #23202e);
}

.au-stepbar__item.is-done .au-stepbar__label {
  color: var(--success, #239b75);
}

.au-stepbar__line {
  width: 24px;
  height: 1px;
  margin-left: 8px;
  background: var(--border, #eae7f0);
}

.au-stepbar__item.is-done .au-stepbar__line {
  background: var(--border-strong, #d5cfe3);
}
</style>
