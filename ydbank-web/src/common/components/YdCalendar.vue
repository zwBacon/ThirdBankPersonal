<script setup lang="ts">
import { computed, ref } from 'vue'
import type { CalendarEvent, YdCalendarEmits, YdCalendarProps } from './types'

interface CalendarCell {
  date: string
  day: number
  inMonth: boolean
  selected: boolean
  disabled: boolean
  events: CalendarEvent[]
}

const props = withDefaults(defineProps<YdCalendarProps>(), {
  modelValue: '',
  min: undefined,
  max: undefined,
  disabledDate: undefined,
  events: () => [],
  size: 'default',
})

const emit = defineEmits<YdCalendarEmits>()

const WEEK_DAYS = ['日', '一', '二', '三', '四', '五', '六']

function pad(value: number): string {
  return String(value).padStart(2, '0')
}

function toISO(year: number, month: number, day: number): string {
  return `${year}-${pad(month)}-${pad(day)}`
}

function monthOf(value: string): { year: number; month: number } {
  const matched = /^(\d{4})-(\d{2})/.exec(value)
  if (matched) {
    return { year: Number(matched[1]), month: Number(matched[2]) }
  }
  const now = new Date()
  return { year: now.getFullYear(), month: now.getMonth() + 1 }
}

const cursor = ref(monthOf(props.modelValue))

const title = computed(() => `${cursor.value.year} 年 ${cursor.value.month} 月`)

function isDisabled(date: string): boolean {
  if (props.min && date < props.min) return true
  if (props.max && date > props.max) return true
  return props.disabledDate ? props.disabledDate(date) : false
}

function createCell(date: string, day: number, inMonth: boolean): CalendarCell {
  return {
    date,
    day,
    inMonth,
    selected: props.modelValue === date,
    disabled: isDisabled(date),
    events: props.events.filter((event) => event.date === date),
  }
}

const cells = computed<CalendarCell[]>(() => {
  const { year, month } = cursor.value
  const offset = new Date(year, month - 1, 1).getDay()
  const daysInMonth = new Date(year, month, 0).getDate()
  const daysInPrevMonth = new Date(year, month - 1, 0).getDate()
  const list: CalendarCell[] = []

  for (let index = offset - 1; index >= 0; index -= 1) {
    const day = daysInPrevMonth - index
    const date = month === 1 ? toISO(year - 1, 12, day) : toISO(year, month - 1, day)
    list.push(createCell(date, day, false))
  }

  for (let day = 1; day <= daysInMonth; day += 1) {
    list.push(createCell(toISO(year, month, day), day, true))
  }

  let nextDay = 1
  while (list.length < 42) {
    const date = month === 12 ? toISO(year + 1, 1, nextDay) : toISO(year, month + 1, nextDay)
    list.push(createCell(date, nextDay, false))
    nextDay += 1
  }

  return list
})

function shiftMonth(delta: number) {
  const { year, month } = cursor.value
  const next = new Date(year, month - 1 + delta, 1)
  cursor.value = { year: next.getFullYear(), month: next.getMonth() + 1 }
  emit('monthChange', cursor.value.year, cursor.value.month)
}

function select(cell: CalendarCell) {
  if (cell.disabled) return
  cursor.value = monthOf(cell.date)
  emit('update:modelValue', cell.date)
  emit('change', cell.date)
}
</script>

<template>
  <div class="yd-calendar" :class="`yd-calendar--${size}`">
    <header class="yd-calendar__header">
      <button type="button" class="yd-calendar__nav" aria-label="上一月" @click="shiftMonth(-1)">‹</button>
      <span class="yd-calendar__title">{{ title }}</span>
      <button type="button" class="yd-calendar__nav" aria-label="下一月" @click="shiftMonth(1)">›</button>
    </header>

    <div class="yd-calendar__week">
      <span v-for="day in WEEK_DAYS" :key="day" class="yd-calendar__weekday">{{ day }}</span>
    </div>

    <div class="yd-calendar__grid">
      <button
        v-for="cell in cells"
        :key="cell.date"
        type="button"
        class="yd-calendar__cell"
        :class="{
          'is-outside': !cell.inMonth,
          'is-selected': cell.selected,
          'is-disabled': cell.disabled,
          'has-event': cell.events.length > 0,
        }"
        :disabled="cell.disabled"
        @click="select(cell)"
      >
        <span>{{ cell.day }}</span>
        <span v-if="cell.events.length > 0" class="yd-calendar__dot" />
      </button>
    </div>
  </div>
</template>

<style scoped>
.yd-calendar {
  width: 100%;
  padding: 12px;
  border: 1px solid var(--yd-border-light);
  border-radius: var(--yd-radius-lg);
  background: var(--yd-bg-panel);
}

.yd-calendar__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.yd-calendar__title {
  font-size: 13px;
  font-weight: 600;
}

.yd-calendar__nav {
  width: 24px;
  height: 24px;
  border: 1px solid var(--yd-border-light);
  border-radius: var(--yd-radius);
  background: var(--yd-bg-panel);
  color: var(--yd-text-secondary);
  cursor: pointer;
}

.yd-calendar__nav:hover {
  border-color: var(--yd-primary);
  color: var(--yd-primary);
}

.yd-calendar__week,
.yd-calendar__grid {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
}

.yd-calendar__weekday {
  padding: 4px 0;
  color: var(--yd-text-tertiary);
  font-size: 12px;
  text-align: center;
}

.yd-calendar__cell {
  position: relative;
  height: 32px;
  border: none;
  border-radius: var(--yd-radius);
  background: transparent;
  color: var(--yd-text-primary);
  font-size: 12px;
  cursor: pointer;
}

.yd-calendar__cell:hover:not(:disabled) {
  background: var(--yd-bg-subtle);
}

.yd-calendar__cell.is-outside {
  color: var(--yd-text-tertiary);
}

.yd-calendar__cell.is-selected {
  background: var(--yd-primary);
  color: var(--yd-text-inverse);
}

.yd-calendar__cell.is-disabled {
  color: var(--yd-text-tertiary);
  text-decoration: line-through;
  cursor: not-allowed;
}

.yd-calendar__dot {
  position: absolute;
  bottom: 3px;
  left: 50%;
  width: 4px;
  height: 4px;
  transform: translateX(-50%);
  border-radius: 50%;
  background: var(--yd-warning);
}

.yd-calendar__cell.is-selected .yd-calendar__dot {
  background: var(--yd-text-inverse);
}
</style>
