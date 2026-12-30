<script setup lang="ts">
import type { YdDialogEmits, YdDialogProps } from './types'

withDefaults(defineProps<YdDialogProps>(), {
  visible: false,
  title: '',
  width: 560,
  closable: true,
  maskClosable: true,
  showFooter: true,
  confirmText: '确定',
  cancelText: '取消',
  loading: false,
})

const emit = defineEmits<YdDialogEmits>()

function close() {
  emit('update:visible', false)
  emit('close')
}

function onMask() {
  emit('cancel')
  close()
}

function cancel() {
  emit('cancel')
  close()
}
</script>

<template>
  <Teleport to="body">
    <Transition name="yd-dialog-fade">
      <div v-if="visible" class="yd-dialog" @click.self="maskClosable && onMask()">
        <div class="yd-dialog__panel" :style="{ width: `${width}px` }" role="dialog" aria-modal="true">
          <header class="yd-dialog__header">
            <span class="yd-dialog__title">{{ title }}</span>
            <button v-if="closable" type="button" class="yd-dialog__close" aria-label="关闭" @click="close">×</button>
          </header>

          <div class="yd-dialog__body">
            <slot />
          </div>

          <footer v-if="showFooter" class="yd-dialog__footer">
            <slot name="footer">
              <button type="button" class="yd-btn" :disabled="loading" @click="cancel">{{ cancelText }}</button>
              <button type="button" class="yd-btn yd-btn--primary" :disabled="loading" @click="emit('confirm')">
                {{ loading ? '处理中…' : confirmText }}
              </button>
            </slot>
          </footer>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<style scoped>
.yd-dialog {
  position: fixed;
  z-index: 1500;
  inset: 0;
  display: flex;
  align-items: flex-start;
  justify-content: center;
  padding: 8vh 24px 24px;
  background: rgba(16, 24, 40, 0.45);
}

.yd-dialog__panel {
  display: flex;
  flex-direction: column;
  max-width: 100%;
  max-height: 84vh;
  border-radius: var(--yd-radius-lg);
  background: var(--yd-bg-panel);
  box-shadow: var(--yd-shadow-pop);
}

.yd-dialog__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 18px;
  border-bottom: 1px solid var(--yd-border-light);
}

.yd-dialog__title {
  font-size: 15px;
  font-weight: 600;
}

.yd-dialog__close {
  border: none;
  background: transparent;
  color: var(--yd-text-tertiary);
  font-size: 16px;
  line-height: 1;
  cursor: pointer;
}

.yd-dialog__close:hover {
  color: var(--yd-danger);
}

.yd-dialog__body {
  flex: 1;
  overflow-y: auto;
  padding: 18px;
}

.yd-dialog__footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  padding: 12px 18px;
  border-top: 1px solid var(--yd-border-light);
}

.yd-dialog-fade-enter-active,
.yd-dialog-fade-leave-active {
  transition: opacity 0.16s ease;
}

.yd-dialog-fade-enter-from,
.yd-dialog-fade-leave-to {
  opacity: 0;
}
</style>
