<script setup lang="ts">
import type { YdLoadingProps } from './types'

withDefaults(defineProps<YdLoadingProps>(), {
  loading: false,
  text: '',
  size: 'default',
  fullscreen: false,
})
</script>

<template>
  <div class="yd-loading">
    <slot />
    <Teleport to="body" :disabled="!fullscreen">
      <Transition name="yd-fade">
        <div v-if="loading" class="yd-loading__mask" :class="{ 'is-fullscreen': fullscreen }">
          <span class="yd-loading__spinner" :class="`yd-loading__spinner--${size}`" aria-hidden="true" />
          <span v-if="text" class="yd-loading__text">{{ text }}</span>
        </div>
      </Transition>
    </Teleport>
  </div>
</template>

<style scoped>
.yd-loading {
  position: relative;
  min-height: 60px;
}

.yd-loading__mask {
  position: absolute;
  z-index: 10;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  border-radius: inherit;
  background: rgba(255, 255, 255, 0.72);
}

.yd-loading__mask.is-fullscreen {
  position: fixed;
  z-index: 2500;
  background: rgba(255, 255, 255, 0.8);
}

.yd-loading__spinner {
  width: 22px;
  height: 22px;
  border: 2px solid var(--yd-border-light);
  border-top-color: var(--yd-primary);
  border-radius: 50%;
  animation: yd-loading-spin 0.75s linear infinite;
}

.yd-loading__spinner--small {
  width: 16px;
  height: 16px;
}

.yd-loading__spinner--large {
  width: 30px;
  height: 30px;
}

.yd-loading__text {
  color: var(--yd-text-secondary);
  font-size: 12px;
}

@keyframes yd-loading-spin {
  to {
    transform: rotate(360deg);
  }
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
