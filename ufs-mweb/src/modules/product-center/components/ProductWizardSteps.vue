<script setup lang="ts">
// ============================================================
// ProductWizardSteps.vue · 五步向导骨架
// 契约：GET /v2/products/{id}/wizard-state
//   steps[].status / errorCount / allowedActions 全部由后端返回
// 约束：步骤名、步骤状态、按钮文案与可用性不在前端定义
// ============================================================
import { computed } from 'vue'
import StepBar from '@/components/StepBar.vue'
import type { AllowedAction, WizardState } from '@/modules/product-center/types/v2'

interface Props {
  wizard: WizardState | null
  loading?: boolean
  readonly?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  loading: false,
  readonly: false,
})

const emit = defineEmits<{
  (e: 'step-change', step: number): void
  (e: 'action', action: AllowedAction): void
}>()

const barSteps = computed(() =>
  (props.wizard?.steps ?? []).map((s) => ({
    key: String(s.step),
    label: s.label,
    description: s.errorCount > 0 ? `${s.errorCount} 项待完善` : undefined,
  })),
)

const currentIndex = computed(() => {
  const cur = props.wizard?.currentStep ?? 1
  const idx = (props.wizard?.steps ?? []).findIndex((s) => s.step === cur)
  return idx >= 0 ? idx : 0
})

/** 点击步骤条：只做步进，步骤是否可进入由后端 status 决定（本轮只透传） */
function onChange(index: number) {
  const target = props.wizard?.steps?.[index]
  if (!target) return
  emit('step-change', target.step)
}

const actions = computed<AllowedAction[]>(() => props.wizard?.allowedActions ?? [])
</script>

<template>
  <section class="pwsteps" :class="{ 'is-loading': loading }">
    <StepBar :steps="barSteps" :current="currentIndex" :clickable="!readonly" @change="onChange" />

    <div class="pwsteps__meta">
      <span v-if="wizard?.draftSavedAt">草稿保存于：{{ wizard.draftSavedAt }}</span>
      <span v-else class="pwsteps__muted">尚未保存草稿</span>
    </div>

    <div class="pwsteps__actions">
      <button type="button" class="pwsteps__btn" :disabled="readonly || currentIndex <= 0"
        @click="onChange(currentIndex - 1)">
        上一步
      </button>
      <button type="button" class="pwsteps__btn"
        :disabled="readonly || !wizard || currentIndex >= (wizard?.steps?.length ?? 0) - 1"
        @click="onChange(currentIndex + 1)">
        下一步
      </button>

      <!-- TODO(第二阶段：动作接口上线后对接)
           保存草稿 / 提交研发准入 / 其它动作：父级按 action.code 分发
           本轮只 emit，不调任何写接口 -->
      <button v-for="a in actions" :key="a.code" type="button" class="pwsteps__btn pwsteps__btn--primary"
        :disabled="readonly || !a.enabled" :title="a.enabled ? '' : (a.message || a.reasonCode || '')"
        @click="emit('action', a)">
        {{ a.label }}
      </button>
    </div>
  </section>
</template>

<style scoped>
.pwsteps {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 12px 16px;
  background: var(--bg-surface);
  border: 1px solid var(--border);
  border-radius: 6px;
}

.pwsteps.is-loading {
  opacity: 0.6;
}

.pwsteps__meta {
  color: var(--text-tertiary);
  font-size: 12px;
}

.pwsteps__muted {
  color: var(--text-tertiary);
}

.pwsteps__actions {
  display: flex;
  gap: 8px;
  justify-content: flex-end;
  flex-wrap: wrap;
}

.pwsteps__btn {
  padding: 4px 14px;
  border-radius: 4px;
  border: 1px solid var(--border);
  background: var(--bg-surface);
  cursor: pointer;
  font-size: 13px;
}

.pwsteps__btn--primary {
  background: var(--primary);
  border-color: var(--primary);
  color: #fff;
}

.pwsteps__btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
</style>
