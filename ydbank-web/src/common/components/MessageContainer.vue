<script setup lang="ts">
import { useMessage } from '@/common/utils/message'

const { messages, remove } = useMessage()
</script>

<template>
  <Teleport to="body">
    <div class="yd-messages">
      <TransitionGroup name="yd-message">
        <div
          v-for="item in messages"
          :key="item.id"
          class="yd-message"
          :class="`yd-message--${item.type}`"
          role="alert"
        >
          <span class="yd-message__content">{{ item.content }}</span>
          <button
            v-if="item.closable"
            type="button"
            class="yd-message__close"
            aria-label="关闭"
            @click="remove(item.id)"
          >
            ×
          </button>
        </div>
      </TransitionGroup>
    </div>
  </Teleport>
</template>

<style scoped>
.yd-messages {
  position: fixed;
  z-index: 3000;
  top: 16px;
  left: 50%;
  display: flex;
  flex-direction: column;
  gap: 8px;
  width: max-content;
  max-width: 80vw;
  transform: translateX(-50%);
  pointer-events: none;
}

.yd-message {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 8px 12px;
  border: 1px solid var(--yd-border-light);
  border-radius: var(--yd-radius);
  background: var(--yd-bg-panel);
  box-shadow: var(--yd-shadow-pop);
  color: var(--yd-text-primary);
  font-size: 13px;
  line-height: 1.5;
  pointer-events: auto;
}

.yd-message--success {
  border-color: rgba(18, 128, 92, 0.35);
  color: var(--yd-success);
}

.yd-message--error {
  border-color: rgba(217, 45, 32, 0.35);
  color: var(--yd-danger);
}

.yd-message--warning {
  border-color: rgba(181, 71, 8, 0.35);
  color: var(--yd-warning);
}

.yd-message--info {
  border-color: rgba(31, 111, 235, 0.3);
  color: var(--yd-primary);
}

.yd-message__content {
  white-space: pre-wrap;
}

.yd-message__close {
  border: none;
  background: transparent;
  color: inherit;
  font-size: 14px;
  line-height: 1;
  cursor: pointer;
  opacity: 0.7;
}

.yd-message__close:hover {
  opacity: 1;
}

.yd-message-enter-active,
.yd-message-leave-active {
  transition: opacity 0.2s ease, transform 0.2s ease;
}

.yd-message-enter-from,
.yd-message-leave-to {
  opacity: 0;
  transform: translateY(-8px);
}
</style>
