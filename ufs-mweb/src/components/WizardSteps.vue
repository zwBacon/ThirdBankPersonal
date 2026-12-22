<script setup lang="ts">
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

const emit = defineEmits<{ (e: 'change', index: number): void }>()

function go(index: number) {
  if (!props.clickable || index === props.current) return
  emit('change', index)
}
</script>

<template>
  <!-- inline style 兜底：display/flex 由组件自身保障，不受外部 class 覆盖 -->
  <div class="wizard-steps" role="navigation" aria-label="产品创建步骤" :style="{
    display: 'flex',
    flexDirection: 'row',
    flexWrap: 'nowrap',
    width: '100%',
  }">
    <div v-for="(step, i) in steps" :key="step.key" class="wizard-steps__item" :class="{
      'is-active': i === current,
      'is-done': i < current,
      'is-clickable': clickable && i !== current,
    }" @click="go(i)">
      <!-- 节点：完成=绿色实心+白勾 / 当前=紫实心+白数字 / 未来=灰空心+灰数字 -->
      <div class="wizard-steps__node">
        <svg v-if="i < current" class="wizard-steps__check" viewBox="0 0 24 24" fill="none" stroke="currentColor"
          stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
          <path d="M5 12.5l4.5 4.5L19 7" />
        </svg>
        <span v-else class="wizard-steps__num">{{ i + 1 }}</span>
      </div>

      <div class="wizard-steps__label">{{ step.label }}</div>
      <div v-if="step.description" class="wizard-steps__desc">{{ step.description }}</div>

      <div v-if="i < steps.length - 1" class="wizard-steps__line" aria-hidden="true" />
    </div>
  </div>
</template>

<style scoped>
.wizard-steps {
  display: flex;
  flex-direction: row;
  flex-wrap: nowrap;
  align-items: flex-start;
  width: 100%;
  gap: 0;
  padding: 20px 0 24px;
  margin-bottom: 16px;
  border-bottom: 1px solid var(--border, rgba(124, 92, 220, 0.12));
  box-sizing: border-box;
  overflow-x: auto;
}

.wizard-steps__item {
  position: relative;
  flex: 1 1 0;
  min-width: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 0 8px;
  user-select: none;
  cursor: default;
}

.wizard-steps__item.is-clickable {
  cursor: pointer;
}

/* ==================== 节点 ==================== */
.wizard-steps__node {
  position: relative;
  width: 34px;
  height: 34px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  background: var(--bg-subtle, #f0ecf8);
  color: var(--text-tertiary, #b8b2c7);
  border: 2px solid transparent;
  font-size: 13px;
  font-weight: 700;
  z-index: 1;
  transition:
    background 0.25s ease,
    color 0.25s ease,
    border-color 0.25s ease,
    box-shadow 0.25s ease,
    transform 0.2s ease;
}

.wizard-steps__num {
  line-height: 1;
  font-variant-numeric: tabular-nums;
}

.wizard-steps__check {
  width: 16px;
  height: 16px;
  color: #fff;
}

/* ==================== 标签 ==================== */
.wizard-steps__label {
  font-size: 12px;
  font-weight: 500;
  color: var(--text-tertiary, #b8b2c7);
  text-align: center;
  line-height: 1.35;
  max-width: 100%;
  word-break: break-word;
  transition: color 0.25s ease, font-weight 0.25s ease;
}

.wizard-steps__desc {
  font-size: 10px;
  color: var(--text-tertiary, #b8b2c7);
  text-align: center;
  line-height: 1.3;
  opacity: 0.75;
}

/* ==================== 连接线 ==================== */
.wizard-steps__line {
  position: absolute;
  top: 17px;
  left: calc(50% + 24px);
  right: calc(-50% + 24px);
  height: 2px;
  background: var(--border, #eae7f0);
  z-index: 0;
  border-radius: 1px;
  transition: background 0.25s ease;
}

/* ==================== 未来态（默认，即无修饰） ==================== */

/* ==================== 当前态（紫） ==================== */
.wizard-steps__item.is-active .wizard-steps__node {
  background: var(--primary, #6c5ce7);
  color: #fff;
  border-color: var(--primary, #6c5ce7);
  box-shadow: 0 0 0 4px var(--primary-ring, rgba(108, 92, 231, 0.14));
}

.wizard-steps__item.is-active .wizard-steps__label {
  color: var(--text-primary, #23202e);
  font-weight: 600;
}


.wizard-steps__item.is-done .wizard-steps__node {
  background: var(--success, #239b75);
  color: #fff;
  border-color: var(--success, #239b75);
  box-shadow: none;
}

.wizard-steps__item.is-done .wizard-steps__label {
  color: var(--success, #239b75);
  font-weight: 500;
}

.wizard-steps__item.is-done .wizard-steps__line {
  background: var(--success-soft, #e8f5ef);
}

/* hover 微动效 */
.wizard-steps__item.is-clickable:hover .wizard-steps__node {
  transform: scale(1.06);
}

.wizard-steps__item.is-clickable:hover .wizard-steps__label {
  color: var(--primary, #6c5ce7);
}

/* ==================== 响应式 ==================== */
@media (max-width: 720px) {
  .wizard-steps__node {
    width: 28px;
    height: 28px;
    font-size: 12px;
  }

  .wizard-steps__check {
    width: 13px;
    height: 13px;
  }

  .wizard-steps__label {
    font-size: 11px;
  }

  .wizard-steps__line {
    top: 14px;
    left: calc(50% + 20px);
    right: calc(-50% + 20px);
  }
}
</style>
