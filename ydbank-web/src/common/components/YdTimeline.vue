<script setup lang="ts">
import type { YdTimelineEmits, YdTimelineProps } from './types'

withDefaults(defineProps<YdTimelineProps>(), {
  items: () => [],
  pending: false,
  direction: 'vertical',
})

const emit = defineEmits<YdTimelineEmits>()
</script>

<template>
  <ul class="yd-timeline" :class="`yd-timeline--${direction}`">
    <li
      v-for="(item, index) in items"
      :key="`${item.title}-${index}`"
      class="yd-timeline__item"
      :class="`is-${item.type ?? 'default'}`"
      @click="emit('itemClick', item, index)"
    >
      <span class="yd-timeline__dot" aria-hidden="true" />
      <div class="yd-timeline__content">
        <div class="yd-timeline__head">
          <span class="yd-timeline__title">{{ item.title }}</span>
          <span v-if="item.time" class="yd-timeline__time">{{ item.time }}</span>
        </div>
        <p v-if="item.content" class="yd-timeline__desc">{{ item.content }}</p>
      </div>
    </li>
    <li v-if="pending" class="yd-timeline__item is-pending">
      <span class="yd-timeline__dot" aria-hidden="true" />
      <div class="yd-timeline__content">
        <span class="yd-timeline__title">进行中…</span>
      </div>
    </li>
  </ul>
</template>

<style scoped>
.yd-timeline {
  display: flex;
  flex-direction: column;
  gap: 0;
  margin: 0;
  padding: 0;
  list-style: none;
}

.yd-timeline__item {
  position: relative;
  display: flex;
  gap: 12px;
  padding: 0 0 16px 0;
}

.yd-timeline__item::before {
  position: absolute;
  top: 14px;
  bottom: 0;
  left: 4px;
  width: 1px;
  background: var(--yd-border-light);
  content: '';
}

.yd-timeline__item:last-child::before {
  display: none;
}

.yd-timeline__dot {
  position: relative;
  z-index: 1;
  flex: none;
  width: 9px;
  height: 9px;
  margin-top: 5px;
  border-radius: 50%;
  background: var(--yd-border);
}

.yd-timeline__item.is-primary .yd-timeline__dot {
  background: var(--yd-primary);
}

.yd-timeline__item.is-success .yd-timeline__dot {
  background: var(--yd-success);
}

.yd-timeline__item.is-warning .yd-timeline__dot {
  background: var(--yd-warning);
}

.yd-timeline__item.is-danger .yd-timeline__dot {
  background: var(--yd-danger);
}

.yd-timeline__item.is-info .yd-timeline__dot {
  background: var(--yd-info);
}

.yd-timeline__item.is-pending .yd-timeline__dot {
  background: var(--yd-primary);
  animation: yd-timeline-pulse 1.2s ease-in-out infinite;
}

.yd-timeline__content {
  flex: 1;
  min-width: 0;
}

.yd-timeline__head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 8px;
}

.yd-timeline__title {
  color: var(--yd-text-primary);
  font-size: 13px;
}

.yd-timeline__time {
  color: var(--yd-text-tertiary);
  font-size: 12px;
}

.yd-timeline__desc {
  margin-top: 2px;
  color: var(--yd-text-secondary);
  font-size: 12px;
  line-height: 1.6;
}

@keyframes yd-timeline-pulse {
  0%,
  100% {
    opacity: 1;
  }
  50% {
    opacity: 0.35;
  }
}
</style>
