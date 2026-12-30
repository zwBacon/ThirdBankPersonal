<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import type { YdCountdownEmits, YdCountdownExpose, YdCountdownProps } from './types'

const props = withDefaults(defineProps<YdCountdownProps>(), {
  seconds: 60,
  autoStart: true,
  format: 'HH:mm:ss',
})

const emit = defineEmits<YdCountdownEmits>()

const remaining = ref(props.seconds)
const running = ref(false)
let timer: number | undefined

const display = computed(() => {
  const total = Math.max(0, remaining.value)
  const hours = Math.floor(total / 3600)
  const minutes = Math.floor((total % 3600) / 60)
  const seconds = total % 60
  const hh = String(hours).padStart(2, '0')
  const mm = String(minutes).padStart(2, '0')
  const ss = String(seconds).padStart(2, '0')
  return props.format === 'HH:mm:ss' ? `${hh}:${mm}:${ss}` : `${mm}:${ss}`
})

function clearTimer() {
  if (timer !== undefined) {
    window.clearInterval(timer)
    timer = undefined
  }
}

function pause() {
  running.value = false
  clearTimer()
}

function start() {
  if (running.value) return
  if (remaining.value <= 0) remaining.value = props.seconds
  running.value = true
  timer = window.setInterval(() => {
    remaining.value -= 1
    emit('change', remaining.value)
    if (remaining.value <= 0) {
      remaining.value = 0
      pause()
      emit('finish')
    }
  }, 1000)
}

function reset() {
  pause()
  remaining.value = props.seconds
  emit('change', remaining.value)
}

onMounted(() => {
  if (props.autoStart) start()
})

onBeforeUnmount(clearTimer)

defineExpose<YdCountdownExpose>({ start, pause, reset })
</script>

<template>
  <span class="yd-countdown" :class="{ 'is-running': running }">{{ display }}</span>
</template>

<style scoped>
.yd-countdown {
  display: inline-flex;
  align-items: center;
  padding: 2px 8px;
  border-radius: var(--yd-radius);
  background: var(--yd-bg-subtle);
  color: var(--yd-text-secondary);
  font-size: 12px;
  font-variant-numeric: tabular-nums;
}

.yd-countdown.is-running {
  color: var(--yd-primary);
}
</style>
