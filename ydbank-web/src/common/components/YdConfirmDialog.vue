<script setup lang="ts">
import type { YdConfirmDialogEmits, YdConfirmDialogProps } from './types'

withDefaults(defineProps<YdConfirmDialogProps>(), {
  visible: false,
  title: '操作确认',
  content: '',
  type: 'warning',
  confirmText: '确定',
  cancelText: '取消',
  loading: false,
  width: 420,
})

const emit = defineEmits<YdConfirmDialogEmits>()

function cancel() {
  emit('update:visible', false)
  emit('cancel')
}
</script>

<template>
  <Teleport to="body">
    <Transition name="yd-fade">
      <div v-if="visible" class="yd-confirm" @click.self="cancel">
        <div class="yd-confirm__panel" :style="{ width: `${width}px` }" role="dialog" aria-modal="true">
          <header class="yd-confirm__header">
            <span class="yd-confirm__icon" :class="`yd-confirm__icon--${type}`" aria-hidden="true">
              {{ type === 'danger' ? '!' : type === 'warning' ? '?' : 'i' }}
            </span>
            <span>{{ title }}</span>
          </header>

          <div class="yd-confirm__body">
            <p v-if="content" class="yd-confirm__content">{{ content }}</p>
            <slot />
          </div>

          <footer class="yd-confirm__footer">
            <button type="button" class="yd-btn" :disabled="loading" @click="cancel">{{ cancelText }}</button>
            <button
              type="button"
              class="yd-btn"
              :class="type === 'danger' ? 'yd-btn--danger' : 'yd-btn--primary'"
              :disabled="loading"
              @click="emit('confirm')"
            >
              {{ loading ? '处理中…' : confirmText }}
            </button>
          </footer>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<style scoped>
.yd-confirm {
  position: fixed;
  z-index: 2000;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  background: rgba(16, 24, 40, 0.45);
}

.yd-confirm__panel {
  max-width: 100%;
  padding: 20px;
  border-radius: var(--yd-radius-lg);
  background: var(--yd-bg-panel);
  box-shadow: var(--yd-shadow-pop);
}

.yd-confirm__header {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 15px;
  font-weight: 600;
}

.yd-confirm__icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 22px;
  height: 22px;
  border-radius: 50%;
  color: var(--yd-text-inverse);
  font-size: 13px;
  font-weight: 700;
}

.yd-confirm__icon--warning {
  background: var(--yd-warning);
}

.yd-confirm__icon--danger {
  background: var(--yd-danger);
}

.yd-confirm__icon--info {
  background: var(--yd-primary);
}

.yd-confirm__body {
  margin: 14px 0 18px;
  color: var(--yd-text-secondary);
}

.yd-confirm__content {
  line-height: 1.6;
}

.yd-confirm__footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

.yd-fade-enter-active,
.yd-fade-leave-active {
  transition: opacity 0.16s ease;
}

.yd-fade-enter-from,
.yd-fade-leave-to {
  opacity: 0;
}
</style>
