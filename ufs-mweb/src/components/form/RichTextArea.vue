<script setup lang="ts">
// [新增] FieldType=richtext（FEATURE_CONFIG_CONTRACT v1.0.2 §0 降级 textarea）
// 说明：不引入 Tiptap（§0 硬约束）；提供简易 Markdown 工具栏（加粗/斜体/无序列表/链接）
import { nextTick, ref } from 'vue'

interface Props {
  modelValue?: string
  maxLength?: number
  rows?: number
  placeholder?: string
  disabled?: boolean
  enableMarkdownToolbar?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  modelValue: '',
  maxLength: undefined,
  rows: 6,
  placeholder: '请输入内容（支持简易 Markdown）',
  disabled: false,
  enableMarkdownToolbar: true,
})

const emit = defineEmits<{
  (e: 'update:modelValue', v: string): void
  (e: 'change', v: string): void
}>()

const textareaRef = ref<HTMLTextAreaElement | null>(null)

function onInput(e: Event) {
  const v = (e.target as HTMLTextAreaElement).value
  emit('update:modelValue', v)
  emit('change', v)
}

function wrapSelection(before: string, after: string, fallback = '文本') {
  if (props.disabled) return
  const el = textareaRef.value
  if (!el) return
  const start = el.selectionStart ?? 0
  const end = el.selectionEnd ?? 0
  const val = props.modelValue ?? ''
  const selected = val.slice(start, end) || fallback
  const next = val.slice(0, start) + before + selected + after + val.slice(end)
  emit('update:modelValue', next)
  emit('change', next)
  nextTick(() => {
    el.focus()
    const pos = start + before.length + selected.length
    el.setSelectionRange(pos, pos)
  })
}

function insertLinePrefix(prefix: string) {
  if (props.disabled) return
  const el = textareaRef.value
  if (!el) return
  const start = el.selectionStart ?? 0
  const val = props.modelValue ?? ''
  const lineStart = val.lastIndexOf('\n', start - 1) + 1
  const next = val.slice(0, lineStart) + prefix + val.slice(lineStart)
  emit('update:modelValue', next)
  emit('change', next)
  nextTick(() => {
    el.focus()
    const pos = start + prefix.length
    el.setSelectionRange(pos, pos)
  })
}

function bold() {
  wrapSelection('**', '**')
}
function italic() {
  wrapSelection('*', '*')
}
function bulletList() {
  insertLinePrefix('- ')
}
function link() {
  wrapSelection('[', '](https://)', '链接')
}
</script>

<template>
  <div class="au-richtext">
    <div v-if="enableMarkdownToolbar && !disabled" class="au-richtext__toolbar">
      <button class="au-richtext__btn" type="button" title="加粗" @click="bold">
        <strong>B</strong>
      </button>
      <button class="au-richtext__btn" type="button" title="斜体" @click="italic">
        <em>I</em>
      </button>
      <button class="au-richtext__btn" type="button" title="无序列表" @click="bulletList">
        • 列表
      </button>
      <button class="au-richtext__btn" type="button" title="链接" @click="link">
        🔗 链接
      </button>
    </div>
    <textarea ref="textareaRef" class="au-richtext__textarea" :value="modelValue ?? ''" :maxlength="maxLength"
      :rows="rows" :placeholder="placeholder" :disabled="disabled" @input="onInput"></textarea>
    <div v-if="maxLength" class="au-richtext__footer">
      {{ (modelValue ?? '').length }} / {{ maxLength }}
    </div>
  </div>
</template>

<style scoped>
.au-richtext {
  display: flex;
  flex-direction: column;
  border: 1px solid var(--border, rgba(124, 92, 220, 0.16));
  border-radius: var(--radius-input, 7px);
  background: var(--bg-panel, #fff);
  overflow: hidden;
  transition: border-color 0.18s, box-shadow 0.18s;
}

.au-richtext:focus-within {
  border-color: var(--primary, #6c5ce7);
  box-shadow: 0 0 0 3px var(--primary-ring, rgba(108, 92, 231, 0.12));
}

.au-richtext__toolbar {
  display: flex;
  gap: 4px;
  padding: 6px 8px;
  border-bottom: 1px solid var(--border, rgba(124, 92, 220, 0.16));
  background: var(--bg-subtle, rgba(124, 92, 220, 0.03));
}

.au-richtext__btn {
  height: 26px;
  padding: 0 10px;
  font-size: 12px;
  color: var(--text-secondary, #5a5a7a);
  background: var(--bg-panel, #fff);
  border: 1px solid var(--border, rgba(124, 92, 220, 0.16));
  border-radius: 5px;
  cursor: pointer;
  transition: all 0.15s;
  font-family: inherit;
}

.au-richtext__btn:hover {
  color: var(--primary, #6c5ce7);
  border-color: var(--primary, #6c5ce7);
}

.au-richtext__textarea {
  width: 100%;
  padding: 10px 12px;
  border: 0;
  outline: none;
  background: transparent;
  font-size: 14px;
  line-height: 1.55;
  color: var(--text-primary, #23202e);
  resize: vertical;
  font-family: inherit;
  box-sizing: border-box;
}

.au-richtext__textarea::placeholder {
  color: var(--text-tertiary, #a5a1b3);
}

.au-richtext__footer {
  padding: 6px 12px;
  font-size: 11px;
  color: var(--text-tertiary, #8a8699);
  text-align: right;
  border-top: 1px solid var(--border, rgba(124, 92, 220, 0.08));
}
</style>
