<script setup lang="ts">
import { watch, onUnmounted } from 'vue'

const props = withDefaults(
  defineProps<{
    open: boolean
    title?: string
    width?: string
    closeOnMask?: boolean
    /** 是否显示右上角关闭按钮 */
    showClose?: boolean
  }>(),
  {
    title: '',
    width: '520px',
    closeOnMask: true,
    showClose: true,
  },
)

const emit = defineEmits<{
  (e: 'update:open', v: boolean): void
  (e: 'close'): void
}>()

function close() {
  emit('update:open', false)
  emit('close')
}

function onEsc(e: KeyboardEvent) {
  if (e.key === 'Escape' && props.open) close()
}

watch(
  () => props.open,
  (v) => {
    if (typeof window === 'undefined') return
    if (v) window.addEventListener('keydown', onEsc)
    else window.removeEventListener('keydown', onEsc)
  },
  { immediate: true },
)

onUnmounted(() => {
  if (typeof window !== 'undefined') window.removeEventListener('keydown', onEsc)
})
</script>

<template>
  <Teleport to="body">
    <Transition name="modal">
      <div v-if="open" class="modal-mask" style="
          position: fixed;
          inset: 0;
          background: rgba(28, 18, 48, 0.35);
          z-index: 1000;
          display: flex;
          align-items: center;
          justify-content: center;
          padding: 20px;
        " role="dialog" aria-modal="true" @click.self="closeOnMask && close()">
        <div class="modal-panel" :style="{
          width,
          background: 'var(--bg-panel)',
          borderRadius: '12px',
          border: '1px solid var(--border)',
          boxShadow: '0 20px 60px rgba(28, 18, 48, .18)',
          maxHeight: '85vh',
          display: 'flex',
          flexDirection: 'column',
          overflow: 'hidden',
        }">
          <header v-if="title || showClose" style="
              padding: 18px 22px;
              border-bottom: 1px solid var(--border);
              display: flex;
              align-items: center;
              justify-content: space-between;
              flex-shrink: 0;
            ">
            <h3 style="margin: 0; font-size: 15px; font-weight: 700; color: var(--text-primary)">
              {{ title }}
            </h3>
            <button v-if="showClose" class="au-btn-icon" aria-label="关闭" @click="close">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round">
                <path d="M6 6l12 12M18 6L6 18" />
              </svg>
            </button>
          </header>

          <div style="flex: 1; overflow-y: auto; padding: 18px 22px">
            <slot />
          </div>

          <footer v-if="$slots.footer" style="
              padding: 14px 22px;
              border-top: 1px solid var(--border);
              display: flex;
              justify-content: flex-end;
              gap: 10px;
              flex-shrink: 0;
            ">
            <slot name="footer" />
          </footer>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<style scoped>
.modal-enter-active,
.modal-leave-active {
  transition: opacity 0.25s ease;
}

.modal-enter-active .modal-panel,
.modal-leave-active .modal-panel {
  transition: transform 0.25s cubic-bezier(0.4, 0, 0.2, 1);
}

.modal-enter-from,
.modal-leave-to {
  opacity: 0;
}

.modal-enter-from .modal-panel,
.modal-leave-to .modal-panel {
  transform: translateY(-12px) scale(0.98);
}
</style>
