<script setup lang="ts">
// [新增] FieldType=file（FEATURE_CONFIG_CONTRACT v1.0.2 §1）
// 说明：当前实现以 base64 data URL 输出到 modelValue；生产环境应替换为真实上传接口
//       待后端提供上传接口后，切换为 FormData + 返回 fileUrl
import { computed, ref } from 'vue'

interface Props {
  modelValue?: string
  accept?: string
  maxSizeMB?: number
  multiple?: boolean
  disabled?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  modelValue: '',
  accept: '*/*',
  maxSizeMB: 10,
  multiple: false,
  disabled: false,
})

const emit = defineEmits<{
  (e: 'update:modelValue', v: string): void
  (e: 'change', v: string): void
  (e: 'error', msg: string): void
}>()

const fileInputRef = ref<HTMLInputElement | null>(null)
const fileName = ref('')

const hasFile = computed(() => !!props.modelValue)

function triggerPick() {
  if (props.disabled) return
  fileInputRef.value?.click()
}

function pickFile(e: Event) {
  const el = e.target as HTMLInputElement
  const files = el.files
  if (!files || files.length === 0) return
  const file = files[0] as File
  const maxBytes = props.maxSizeMB * 1024 * 1024
  if (file.size > maxBytes) {
    emit('error', `文件大小超过 ${props.maxSizeMB}MB 限制`)
    el.value = ''
    return
  }
  fileName.value = file.name
  const reader = new FileReader()
  reader.onload = () => {
    const v = String(reader.result || '')
    emit('update:modelValue', v)
    emit('change', v)
    el.value = ''
  }
  reader.onerror = () => {
    emit('error', '文件读取失败')
    el.value = ''
  }
  reader.readAsDataURL(file)
}

function clear() {
  emit('update:modelValue', '')
  emit('change', '')
  fileName.value = ''
}
</script>

<template>
  <div class="au-file-upload" :class="{ 'is-disabled': disabled }">
    <input ref="fileInputRef" type="file" class="au-file-upload__input" :accept="accept" :multiple="multiple"
      :disabled="disabled" @change="pickFile" />
    <div v-if="!hasFile" class="au-file-upload__empty" @click="triggerPick">
      <span class="au-file-upload__icon" aria-hidden="true">📎</span>
      <span class="au-file-upload__text">点击上传文件（≤ {{ maxSizeMB }}MB）</span>
    </div>
    <div v-else class="au-file-upload__file">
      <span class="au-file-upload__icon">📄</span>
      <span class="au-file-upload__name">{{ fileName || '已上传文件' }}</span>
      <button v-if="!disabled" class="au-file-upload__clear" type="button" @click="clear">移除</button>
    </div>
  </div>
</template>

<style scoped>
.au-file-upload {
  display: flex;
  flex-direction: column;
}

.au-file-upload.is-disabled {
  opacity: 0.6;
}

.au-file-upload__input {
  display: none;
}

.au-file-upload__empty {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 14px 16px;
  border: 1px dashed var(--border-strong, rgba(124, 92, 220, 0.3));
  border-radius: var(--radius-input, 7px);
  background: var(--bg-subtle, rgba(124, 92, 220, 0.03));
  cursor: pointer;
  transition: border-color 0.15s, background 0.15s;
}

.au-file-upload__empty:hover {
  border-color: var(--primary, #6c5ce7);
  background: rgba(108, 92, 231, 0.06);
}

.au-file-upload__file {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 14px;
  border: 1px solid var(--border, rgba(124, 92, 220, 0.16));
  border-radius: var(--radius-input, 7px);
  background: var(--bg-panel, #fff);
}

.au-file-upload__icon {
  font-size: 18px;
  line-height: 1;
}

.au-file-upload__text {
  font-size: 13px;
  color: var(--text-tertiary, #8a8699);
}

.au-file-upload__name {
  flex: 1;
  min-width: 0;
  font-size: 13px;
  color: var(--text-primary, #23202e);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.au-file-upload__clear {
  padding: 0 8px;
  font-size: 12px;
  color: #dc2626;
  background: none;
  border: none;
  cursor: pointer;
}
</style>
