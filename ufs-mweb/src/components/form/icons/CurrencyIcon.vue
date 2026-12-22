<script setup lang="ts">
// 币种徽章（v2.0 · 无实心 / 单色 / 文字优先）
// 参照 1.html 的 prefix-sym / prefix-code 风格
// 提供 3 种形态：combined（¥ CNY）/ code（CNY）/ symbol（¥）
import { computed } from 'vue'
import { getCurrencyMeta } from '@/constants/currency'

interface Props {
  code?: string | null
  /** 呈现形态 */
  variant?: 'symbol' | 'code' | 'combined'
  /** 是否带描边框（模拟胶囊感） */
  bordered?: boolean
  /** 尺寸 */
  size?: 'sm' | 'md' | 'lg'
  /** 鼠标悬停是否显示完整名称（如：人民币 · CNY） */
  showTooltip?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  code: 'CNY',
  variant: 'combined',
  bordered: false,
  size: 'md',
  showTooltip: true,
})

const meta = computed(() => getCurrencyMeta(props.code))
const title = computed(() =>
  props.showTooltip ? `${meta.value.label} · ${meta.value.code}` : undefined,
)
</script>

<template>
  <span class="currency-icon" :class="[
    `currency-icon--${size}`,
    `currency-icon--${variant}`,
    { 'currency-icon--bordered': bordered },
  ]" :title="title" :aria-label="title" role="img">
    <span v-if="variant !== 'code'" class="currency-icon__symbol">{{ meta.symbol }}</span>
    <span v-if="variant === 'combined'" class="currency-icon__gap" aria-hidden="true" />
    <span v-if="variant !== 'symbol'" class="currency-icon__code">{{ meta.code }}</span>
  </span>
</template>

<style scoped>
.currency-icon {
  display: inline-flex;
  align-items: center;
  flex-shrink: 0;
  color: var(--au-text-muted, #8a8699);
  font-weight: 600;
  line-height: 1;
  letter-spacing: 0.02em;
  user-select: none;
  white-space: nowrap;
  transition: color 0.18s ease;
}

/* 描边胶囊变体（可选） */
.currency-icon--bordered {
  padding: 1px 6px;
  border: 1px solid var(--au-line, rgba(124, 92, 220, 0.16));
  border-radius: 4px;
}

/* 符号 */
.currency-icon__symbol {
  font-weight: 700;
  letter-spacing: -0.01em;
}

/* 代码 */
.currency-icon__code {
  font-weight: 600;
  letter-spacing: 0.06em;
}

/* combined 中间留小间距 */
.currency-icon__gap {
  display: inline-block;
  width: 4px;
}

/* 尺寸 */
.currency-icon--sm .currency-icon__symbol {
  font-size: 13px;
}

.currency-icon--sm .currency-icon__code {
  font-size: 9px;
}

.currency-icon--md .currency-icon__symbol {
  font-size: 15px;
}

.currency-icon--md .currency-icon__code {
  font-size: 10px;
}

.currency-icon--lg .currency-icon__symbol {
  font-size: 17px;
}

.currency-icon--lg .currency-icon__code {
  font-size: 11px;
}
</style>
