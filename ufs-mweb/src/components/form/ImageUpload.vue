<script setup lang="ts">
// [新增] FieldType=image（FEATURE_CONFIG_CONTRACT v1.0.2 §1）
import { computed, ref } from 'vue'

interface Props {
  modelValue?: string
  accept?: string
  maxSizeMB?: number
  previewable?: boolean
  disabled?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  modelValue: '',
  accept: 'image/*',
  maxSizeMB: 5,
  previewable: true,
  disabled: false,
})

const emit = defineEmits<{
  (e: 'update:modelValue', v: string): void
  (e: 'change', v: string): void
  (e: 'error', msg: string): void
}>()

const fileInputRef = ref<HTMLInputElement | null>(null)
const hasImage = computed(() => !!props.modelValue)

function triggerPick() {
  if (props.disabled) return
  fileInputRef.value?.click()
}

function pickFile(e: Event) {
  const el = e.target as HTMLInputElement
  const files = el.files
  if (!files || files.length === 0) return
  const file = files[0] as File
  if (!file.type.startsWith('image/')) {
    emit('error', '请选择图片文件')
    el.value = ''
    return
  }
  const maxBytes = props.maxSizeMB * 1024 * 1024
  if (file.size > maxBytes) {
    emit('error', `图片超过 ${props.maxSizeMB}MB 限制`)
    el.value = ''
    return
  }
  const reader = new FileReader()
  reader.onload = () => {
    const v = String(reader.result || '')
    emit('update:modelValue', v)
    emit('change', v)
    el.value = ''
  }
  reader.onerror = () => {
    emit('error', '图片读取失败')
    el.value = ''
  }
  reader.readAsDataURL(file)
}

function clear() {
  emit('update:modelValue', '')
  emit('change', '')
}
</script>

<template>
  <div class="au-image-upload" :class="{ 'is-disabled': disabled }">
    <input ref="fileInputRef" type="file" class="au-image-upload__input" :accept="accept" :disabled="disabled"
      @change="pickFile" />
    <div v-if="!hasImage" class="au-image-upload__empty" @click="triggerPick">
      <span class="au-image-upload__icon" aria-hidden="true">🖼</span>
      <span class="au-image-upload__text">点击上传图片（≤ {{ maxSizeMB }}MB）</span>
    </div>
    <div v-else class="au-image-upload__preview-wrap">
      <img v-if="previewable" class="au-image-upload__preview" :src="modelValue" alt="preview" />
      <div class="au-image-upload__actions">
        <button v-if="!disabled" class="au-image-upload__btn" type="button" @click="triggerPick">更换</button>
        <button v-if="!disabled" class="au-image-upload__btn danger" type="button" @click="clear">移除</button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.au-image-upload {
  display: flex;
  flex-direction: column;
}

.au-image-upload.is-disabled {
  opacity: 0.6;
}

.au-image-upload__input {
  display: none;
}

.au-image-upload__empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 24px;
  border: 1px dashed var(--border-strong, rgba(124, 92, 220, 0.3));
  border-radius: var(--radius-input, 7px);
  background: var(--bg-subtle, rgba(124, 92, 220, 0.03));
  cursor: pointer;
  transition: border-color 0.15s, background 0.15s;
  min-height: 120px;
}

.au-image-upload__empty:hover {
  border-color: var(--primary, #6c5ce7);
  background: rgba(108, 92, 231, 0.06);
}

.au-image-upload__icon {
  font-size: 28px;
  line-height: 1;
}

.au-image-upload__text {
  font-size: 12px;
  color: var(--text-tertiary, #8a8699);
}

.au-image-upload__preview-wrap {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.au-image-upload__preview {
  width: 100%;
  max-width: 240px;
  max-height: 160px;
  object-fit: cover;
  border: 1px solid var(--border, rgba(124, 92, 220, 0.16));
  border-radius: var(--radius-input, 7px);
  background: var(--bg-subtle, rgba(124, 92, 220, 0.03));
}

.au-image-upload__actions {
  display: flex;
  gap: 8px;
}

.au-image-upload__btn {
  height: 28px;
  padding: 0 12px;
  font-size: 12px;
  color: var(--primary, #6c5ce7);
  background: var(--primary-soft, rgba(108, 92, 231, 0.08));
  border: 1px solid var(--primary, #6c5ce7);
  border-radius: 6px;
  cursor: pointer;
}

.au-image-upload__btn.danger {
  color: #dc2626;
  background: rgba(220, 38, 38, 0.06);
  border-color: rgba(220, 38, 38, 0.35);
}
</style>
