<script setup lang="ts">
/**
 * 通用标签展示组件
 * - 输入：英文逗号分隔字符串（也兼容数组 / 中文逗号）
 * - 输出：一组浅色标签，同 tag 颜色稳定（内容 hash），不同 tag 尽可能不同色
 * - 支持 max 上限，超出显示 +N
 */
import { computed } from 'vue'

interface Props {
  /** 英文逗号分隔字符串，或数组 */
  value?: string | string[] | null
  /** 分隔符，默认英文逗号 */
  separator?: string
  /** 最多显示多少个，0 = 不限制 */
  max?: number
  /** 空值展示 */
  emptyText?: string
}

const props = withDefaults(defineProps<Props>(), {
  value: '',
  separator: ',',
  max: 0,
  emptyText: '—',
})

/** 8 组浅色对：背景透明色 + 深色字，与 Pearl Purple 主题协调 */
const PALETTE: ReadonlyArray<{ bg: string; fg: string }> = [
  { bg: 'rgba(129, 114, 184, 0.12)', fg: '#6b5aa6' }, // 紫（主题色）
  { bg: 'rgba(71, 123, 216, 0.12)', fg: '#3d6bc4' },  // 蓝
  { bg: 'rgba(35, 155, 117, 0.12)', fg: '#1f8766' },  // 绿
  { bg: 'rgba(195, 138, 53, 0.13)', fg: '#a8712a' },  // 橙
  { bg: 'rgba(216, 94, 104, 0.12)', fg: '#c24852' },  // 红
  { bg: 'rgba(90, 155, 213, 0.13)', fg: '#3a7bb8' },  // 浅蓝
  { bg: 'rgba(163, 84, 170, 0.12)', fg: '#8b3f92' },  // 粉紫
  { bg: 'rgba(52, 152, 134, 0.13)', fg: '#1a8070' },  // 青
]

const tags = computed<string[]>(() => {
  const raw = props.value
  if (!raw) return []
  const arr = Array.isArray(raw) ? raw : String(raw).split(/[,，]/)
  return arr.map((s) => String(s).trim()).filter(Boolean)
})

const visible = computed<string[]>(() =>
  props.max > 0 ? tags.value.slice(0, props.max) : tags.value,
)

const overflow = computed<number>(() =>
  props.max > 0 ? Math.max(0, tags.value.length - props.max) : 0,
)

function colorOf(tag: string): { bg: string; fg: string } {
  let h = 0
  for (let i = 0; i < tag.length; i++) h = (h * 31 + tag.charCodeAt(i)) >>> 0
  return PALETTE[h % PALETTE.length]!
}
</script>

<template>
  <div v-if="tags.length" class="tag-list">
    <span v-for="tag in visible" :key="tag" class="tag-list__item" :style="{
      background: colorOf(tag).bg,
      color: colorOf(tag).fg,
    }" :title="tag">
      {{ tag }}
    </span>
    <span v-if="overflow > 0" class="tag-list__more" :title="tags.slice(max).join(separator)">
      +{{ overflow }}
    </span>
  </div>
  <span v-else class="tag-list__empty">{{ emptyText }}</span>
</template>

<style scoped>
.tag-list {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
  align-items: center;
}

.tag-list__item {
  display: inline-block;
  padding: 1px 8px;
  border-radius: 4px;
  font-size: 11px;
  font-weight: 500;
  line-height: 1.6;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.tag-list__more {
  display: inline-block;
  padding: 1px 6px;
  border-radius: 4px;
  font-size: 11px;
  font-weight: 500;
  line-height: 1.6;
  background: var(--bg-subtle, #f0ecf8);
  color: var(--text-tertiary, #8a8699);
}

.tag-list__empty {
  color: var(--text-tertiary, #b8b2c7);
  font-size: 12px;
}
</style>
