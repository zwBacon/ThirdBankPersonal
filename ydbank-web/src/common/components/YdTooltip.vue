<script setup lang="ts">
import { computed, ref } from 'vue'
import type { YdTooltipEmits, YdTooltipProps } from './types'

const props = withDefaults(defineProps<YdTooltipProps>(), {
  content: '',
  placement: 'top',
  trigger: 'hover',
  maxWidth: 240,
  disabled: false,
})

const emit = defineEmits<YdTooltipEmits>()

const visible = ref(false)

const popStyle = computed(() => ({ maxWidth: `${props.maxWidth}px` }))

function show() {
  if (props.disabled) return
  visible.value = true
  emit('show')
}

function hide() {
  if (!visible.value) return
  visible.value = false
  emit('hide')
}

function onTrigger() {
  if (props.trigger !== 'click' || props.disabled) return
  if (visible.value) {
    hide()
  } else {
    show()
  }
}
</script>

<template>
  <span
    class="yd-tooltip"
    @mouseenter="trigger === 'hover' && show()"
    @mouseleave="trigger === 'hover' && hide()"
    @click="onTrigger"
  >
    <slot />
    <span
      v-if="visible && content"
      class="yd-tooltip__pop"
      :class="`yd-tooltip__pop--${placement}`"
      :style="popStyle"
      role="tooltip"
    >
      {{ content }}
    </span>
  </span>
</template>

<style scoped>
.yd-tooltip {
  position: relative;
  display: inline-flex;
}

.yd-tooltip__pop {
  position: absolute;
  z-index: 40;
  padding: 6px 10px;
  border-radius: var(--yd-radius);
  background: rgba(16, 24, 40, 0.92);
  color: var(--yd-text-inverse);
  font-size: 12px;
  line-height: 1.5;
  white-space: normal;
  box-shadow: var(--yd-shadow-pop);
}

.yd-tooltip__pop--top {
  bottom: calc(100% + 6px);
  left: 50%;
  transform: translateX(-50%);
}

.yd-tooltip__pop--bottom {
  top: calc(100% + 6px);
  left: 50%;
  transform: translateX(-50%);
}

.yd-tooltip__pop--left {
  right: calc(100% + 6px);
  top: 50%;
  transform: translateY(-50%);
}

.yd-tooltip__pop--right {
  left: calc(100% + 6px);
  top: 50%;
  transform: translateY(-50%);
}
</style>
