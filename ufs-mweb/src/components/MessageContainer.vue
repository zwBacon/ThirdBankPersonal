<script setup lang="ts">
import { useMessage } from '@/composables/useMessage'

const { messages, remove } = useMessage()
</script>

<template>
  <Teleport to="body">
    <TransitionGroup name="msg" tag="div" class="message-container">
      <div v-for="m in messages" :key="m.id" class="message" :class="`message--${m.type}`" role="alert"
        aria-live="polite">
        <span class="message-icon" aria-hidden="true">
          <!-- 成功 -->
          <svg v-if="m.type === 'success'" viewBox="0 0 24 24">
            <circle cx="12" cy="12" r="9" />
            <path d="M8.5 12.5l2.5 2.5 4.5-5" />
          </svg>
          <!-- 错误 -->
          <svg v-else-if="m.type === 'error'" viewBox="0 0 24 24">
            <circle cx="12" cy="12" r="9" />
            <path d="M15 9l-6 6M9 9l6 6" />
          </svg>
          <!-- 警告 -->
          <svg v-else-if="m.type === 'warning'" viewBox="0 0 24 24">
            <path d="M12 3l9 16H3z" />
            <path d="M12 10v4" />
            <circle cx="12" cy="17" r="0.6" fill="currentColor" stroke="none" />
          </svg>
          <!-- 信息 -->
          <svg v-else-if="m.type === 'info'" viewBox="0 0 24 24">
            <circle cx="12" cy="12" r="9" />
            <path d="M12 11v5" />
            <circle cx="12" cy="8" r="0.6" fill="currentColor" stroke="none" />
          </svg>
          <!-- 加载中 -->
          <svg v-else class="message-spinner" viewBox="0 0 24 24">
            <circle cx="12" cy="12" r="9" />
          </svg>
        </span>

        <span class="message-content">{{ m.content }}</span>

        <button v-if="m.closable" type="button" class="message-close" aria-label="关闭" @click="remove(m.id)">
          <svg viewBox="0 0 24 24">
            <path d="M6 6l12 12M18 6L6 18" />
          </svg>
        </button>
      </div>
    </TransitionGroup>
  </Teleport>
</template>

<style scoped>
@import '@/assets/styles/variables.css';

.message-container {
  position: fixed;
  top: 24px;
  left: 50%;
  transform: translateX(-50%);
  z-index: 9999;
  display: flex;
  flex-direction: column;
  gap: 10px;
  width: 90vw;
  max-width: 480px;
  pointer-events: none;
}

/* ===== 类型主题色 ===== */
.message--success {
  --mc: #43a047;
  --mc-bg: rgba(67, 160, 71, 0.08);
  --mc-border: rgba(67, 160, 71, 0.28);
}

.message--error {
  --mc: #ec407a;
  --mc-bg: rgba(236, 64, 122, 0.08);
  --mc-border: rgba(236, 64, 122, 0.28);
}

.message--warning {
  --mc: #ffa726;
  --mc-bg: rgba(255, 167, 38, 0.1);
  --mc-border: rgba(255, 167, 38, 0.3);
}

.message--info {
  --mc: #42a5f5;
  --mc-bg: rgba(66, 165, 245, 0.08);
  --mc-border: rgba(66, 165, 245, 0.28);
}

.message--loading {
  --mc: #7e57c2;
  --mc-bg: rgba(126, 87, 194, 0.08);
  --mc-border: rgba(126, 87, 194, 0.28);
}

.message {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 14px;
  background: var(--mc-bg);
  backdrop-filter: blur(12px) saturate(160%);
  -webkit-backdrop-filter: blur(12px) saturate(160%);
  border: 1px solid var(--mc-border);
  border-radius: 12px;
  box-shadow: 0 8px 24px rgba(28, 18, 48, 0.08);
  pointer-events: auto;
  font-size: 13px;
  line-height: 1.5;
  color: var(--text-primary);
}

.message-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  width: 22px;
  height: 22px;
  color: var(--mc);
}

.message-icon svg {
  width: 22px;
  height: 22px;
  stroke: currentColor;
  stroke-width: 1.8;
  fill: none;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.message-spinner {
  animation: msg-spin 0.8s linear infinite;
  stroke-dasharray: 42 14;
  transform-origin: 50% 50%;
}

@keyframes msg-spin {
  to {
    transform: rotate(360deg);
  }
}

.message-content {
  flex: 1;
  min-width: 0;
  word-break: break-word;
  font-weight: 500;
}

.message-close {
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  width: 22px;
  height: 22px;
  padding: 0;
  background: none;
  border: none;
  border-radius: 6px;
  cursor: pointer;
  color: rgba(26, 22, 38, 0.4);
  transition: all var(--transition);
}

.message-close:hover {
  background: rgba(26, 22, 38, 0.06);
  color: rgba(26, 22, 38, 0.7);
}

.message-close svg {
  width: 16px;
  height: 16px;
  stroke: currentColor;
  stroke-width: 1.8;
  fill: none;
  stroke-linecap: round;
}

/* ===== 进出场动画 ===== */
.msg-enter-active {
  transition:
    opacity 0.32s cubic-bezier(0.23, 1, 0.32, 1),
    transform 0.32s cubic-bezier(0.23, 1, 0.32, 1);
}

.msg-leave-active {
  position: absolute;
  left: 0;
  right: 0;
  transition:
    opacity 0.3s cubic-bezier(0.23, 1, 0.32, 1),
    transform 0.3s cubic-bezier(0.23, 1, 0.32, 1);
}

.msg-move {
  transition: transform 0.32s cubic-bezier(0.23, 1, 0.32, 1);
}

.msg-enter-from {
  opacity: 0;
  transform: translateY(-16px) scale(0.96);
}

.msg-leave-to {
  opacity: 0;
  transform: translateY(-16px) scale(0.96);
}

@media print {
  .message-container {
    display: none !important;
  }
}
</style>
