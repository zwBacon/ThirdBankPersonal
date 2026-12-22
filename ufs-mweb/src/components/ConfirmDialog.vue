<script setup lang="ts">
import { nextTick, ref, watch } from 'vue'
import Modal from './Modal.vue'
import { useConfirm } from '@/composables/useConfirm'

const { state, handleConfirm, handleCancel, handleUpdateOpen } = useConfirm()

const confirmBtnRef = ref<HTMLButtonElement>()
const cancelBtnRef = ref<HTMLButtonElement>()

// 打开时聚焦：危险操作默认聚焦「取消」，其他聚焦「确认」
watch(
  () => state.open,
  (open) => {
    if (!open) return
    nextTick(() => {
      const target = state.type === 'danger' ? cancelBtnRef.value : confirmBtnRef.value
      target?.focus()
    })
  },
)
</script>

<template>
  <Modal :open="state.open" :show-close="false" :close-on-mask="state.closeOnMask && !state.loading" width="420px"
    @update:open="handleUpdateOpen">
    <div class="confirm-body">
      <div class="confirm-icon" :class="`confirm-icon--${state.type}`" aria-hidden="true">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"
          stroke-linejoin="round">
          <template v-if="state.type === 'danger'">
            <circle cx="12" cy="12" r="9" />
            <path d="M12 7.5v6" />
            <circle cx="12" cy="16.5" r="0.6" fill="currentColor" stroke="none" />
          </template>
          <template v-else-if="state.type === 'warning'">
            <path d="M12 3l9 16H3z" />
            <path d="M12 10v4" />
            <circle cx="12" cy="17" r="0.6" fill="currentColor" stroke="none" />
          </template>
          <template v-else-if="state.type === 'info'">
            <circle cx="12" cy="12" r="9" />
            <path d="M12 11v5" />
            <circle cx="12" cy="8" r="0.6" fill="currentColor" stroke="none" />
          </template>
          <template v-else-if="state.type === 'success'">
            <circle cx="12" cy="12" r="9" />
            <path d="M8.5 12.5l2.5 2.5 4.5-5" />
          </template>
          <template v-else>
            <circle cx="12" cy="12" r="9" />
            <path d="M9.5 9.2a2.5 2.5 0 015 0c0 1.6-2.5 2.1-2.5 3.6" />
            <circle cx="12" cy="16.6" r="0.6" fill="currentColor" stroke="none" />
          </template>
        </svg>
      </div>

      <div class="confirm-text">
        <h4 v-if="state.title" class="confirm-title">{{ state.title }}</h4>
        <p v-if="state.content" class="confirm-content">{{ state.content }}</p>
      </div>
    </div>

    <template #footer>
      <button v-if="state.showCancel" ref="cancelBtnRef" class="au-btn-ghost" type="button" :disabled="state.loading"
        @click="handleCancel">
        {{ state.cancelText }}
      </button>
      <button ref="confirmBtnRef" class="confirm-submit" :class="`confirm-submit--${state.type}`" type="button"
        :disabled="state.loading" @click="handleConfirm">
        <span v-if="state.loading" class="confirm-spinner" aria-hidden="true" />
        {{ state.confirmText }}
      </button>
    </template>
  </Modal>
</template>

<style scoped>
.confirm-body {
  display: flex;
  align-items: flex-start;
  gap: 16px;
  padding: 8px 0 4px;
}

.confirm-icon {
  flex-shrink: 0;
  width: 44px;
  height: 44px;
  border-radius: 50%;
  display: grid;
  place-items: center;
}

.confirm-icon svg {
  width: 24px;
  height: 24px;
}

.confirm-icon--confirm {
  background: var(--primary-soft);
  color: var(--primary);
}

.confirm-icon--warning {
  background: var(--warning-soft);
  color: var(--warning);
}

.confirm-icon--danger {
  background: var(--danger-soft);
  color: var(--danger);
}

.confirm-icon--info {
  background: var(--info-soft);
  color: var(--info);
}

.confirm-icon--success {
  background: var(--success-soft);
  color: var(--success);
}

.confirm-text {
  flex: 1;
  min-width: 0;
  padding-top: 2px;
}

.confirm-title {
  margin: 0 0 6px;
  font-size: 14.5px;
  font-weight: 700;
  color: var(--text-primary);
  line-height: 1.4;
}

.confirm-content {
  margin: 0;
  font-size: 12.5px;
  line-height: 1.6;
  color: var(--text-secondary);
  word-break: break-word;
}

/* 确认按钮：不复用 au-btn-primary，因语义色需覆盖背景 */
.confirm-submit {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  min-width: 76px;
  padding: 8px 16px;
  border-radius: var(--radius-btn);
  border: none;
  color: #fff;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  transition:
    background var(--transition),
    filter var(--transition);
}

.confirm-submit:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.confirm-submit--confirm {
  background: var(--primary);
}

.confirm-submit--confirm:hover:not(:disabled) {
  background: var(--primary-hover);
}

.confirm-submit--danger {
  background: var(--danger);
}

.confirm-submit--warning {
  background: var(--warning);
}

.confirm-submit--info {
  background: var(--info);
}

.confirm-submit--success {
  background: var(--success);
}

.confirm-submit--danger:hover:not(:disabled),
.confirm-submit--warning:hover:not(:disabled),
.confirm-submit--info:hover:not(:disabled),
.confirm-submit--success:hover:not(:disabled) {
  filter: brightness(0.92);
}

.confirm-spinner {
  width: 12px;
  height: 12px;
  border: 2px solid rgba(255, 255, 255, 0.4);
  border-top-color: #fff;
  border-radius: 50%;
  animation: confirm-spin 0.7s linear infinite;
}

@keyframes confirm-spin {
  to {
    transform: rotate(360deg);
  }
}
</style>
