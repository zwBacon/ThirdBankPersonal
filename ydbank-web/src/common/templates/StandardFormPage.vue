<script setup lang="ts">
import { ref } from 'vue'
import YdLoading from '@/common/components/YdLoading.vue'
import type {
  FormValidateResult,
  StandardFormPageEmits,
  StandardFormPageProps,
} from './types'

/**
 * 标准表单页模板：分组表单 + 校验 + 暂存 + 提交。
 *
 * 插槽：
 * - `group-${key}`  各分组表单项内容（分组见 props.groups）
 * - footer          自定义底部操作区
 *
 * 暴露：
 * - validate(values) 按 props.rules 校验，返回 { valid, errors }
 * - errors           最近一次校验的字段错误
 */
const props = withDefaults(defineProps<StandardFormPageProps>(), {
  groups: () => [],
  rules: () => ({}),
  loading: false,
  submitting: false,
  savingDraft: false,
  submitText: '提交',
  draftText: '暂存',
  showDraft: true,
  showCancel: false,
})

const emit = defineEmits<StandardFormPageEmits>()

const errors = ref<Record<string, string[]>>({})

function isEmpty(value: unknown): boolean {
  if (value === null || value === undefined) return true
  if (typeof value === 'string') return value.trim() === ''
  if (Array.isArray(value)) return value.length === 0
  return false
}

function validate(values: Record<string, unknown>): FormValidateResult {
  const next: Record<string, string[]> = {}

  Object.entries(props.rules).forEach(([field, rules]) => {
    const value = values[field]
    const messages: string[] = []

    rules.forEach((rule) => {
      if (rule.required && isEmpty(value)) {
        messages.push(rule.message)
        return
      }
      if (rule.validator && !isEmpty(value) && !rule.validator(value)) {
        messages.push(rule.message)
      }
    })

    if (messages.length > 0) next[field] = messages
  })

  errors.value = next
  return { valid: Object.keys(next).length === 0, errors: next }
}

defineExpose({ validate, errors })
</script>

<template>
  <div class="yd-form-page">
    <YdLoading :loading="loading">
      <section v-for="group in groups" :key="group.key" class="yd-form-page__group yd-card">
        <header class="yd-form-page__group-head">
          <h3 class="yd-form-page__group-title">{{ group.title }}</h3>
          <p v-if="group.description" class="yd-form-page__group-desc">{{ group.description }}</p>
        </header>
        <div class="yd-form-page__group-body">
          <slot :name="`group-${group.key}`" />
        </div>
      </section>

      <slot v-if="groups.length === 0" />
    </YdLoading>

    <div v-if="Object.keys(errors).length > 0" class="yd-form-page__errors" role="alert">
      <p v-for="(messages, field) in errors" :key="field" class="yd-form-page__error-line">
        {{ field }}：{{ messages.join('；') }}
      </p>
    </div>

    <footer class="yd-form-page__footer">
      <slot name="footer">
        <button
          v-if="showCancel"
          type="button"
          class="yd-btn"
          :disabled="submitting || savingDraft"
          @click="emit('cancel')"
        >
          取消
        </button>
        <button
          v-if="showDraft"
          type="button"
          class="yd-btn"
          :disabled="submitting || savingDraft"
          @click="emit('draft')"
        >
          {{ savingDraft ? '暂存中…' : draftText }}
        </button>
        <button
          type="button"
          class="yd-btn yd-btn--primary"
          :disabled="submitting || savingDraft"
          @click="emit('submit')"
        >
          {{ submitting ? '提交中…' : submitText }}
        </button>
      </slot>
    </footer>
  </div>
</template>

<style scoped>
.yd-form-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.yd-form-page__group {
  padding: 16px 18px;
}

.yd-form-page__group-head {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--yd-border-light);
  margin-bottom: 14px;
}

.yd-form-page__group-title {
  font-size: 14px;
  font-weight: 600;
}

.yd-form-page__group-desc {
  color: var(--yd-text-tertiary);
  font-size: 12px;
}

.yd-form-page__group-body {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 16px;
}

.yd-form-page__errors {
  padding: 10px 14px;
  border: 1px solid rgba(217, 45, 32, 0.3);
  border-radius: var(--yd-radius);
  background: rgba(217, 45, 32, 0.06);
  color: var(--yd-danger);
  font-size: 12px;
}

.yd-form-page__footer {
  position: sticky;
  bottom: 0;
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  padding: 12px 16px;
  border-top: 1px solid var(--yd-border-light);
  background: var(--yd-bg-panel);
}
</style>
