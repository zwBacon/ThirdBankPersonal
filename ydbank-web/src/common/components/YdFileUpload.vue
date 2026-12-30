<script setup lang="ts">
import { ref } from 'vue'
import type { UploadFileItem, YdFileUploadEmits, YdFileUploadProps } from './types'

const props = withDefaults(defineProps<YdFileUploadProps>(), {
  modelValue: () => [],
  accept: '',
  maxSizeMb: 20,
  maxCount: 10,
  multiple: false,
  disabled: false,
  tip: '',
  request: undefined,
})

const emit = defineEmits<YdFileUploadEmits>()

const inputRef = ref<HTMLInputElement | null>(null)
const uploading = ref(false)

function pick() {
  if (props.disabled || uploading.value) return
  inputRef.value?.click()
}

function formatSize(size: number): string {
  if (size < 1024) return `${size} B`
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`
  return `${(size / 1024 / 1024).toFixed(2)} MB`
}

async function handleChange(event: Event) {
  const input = event.target as HTMLInputElement
  const files = Array.from(input.files ?? [])
  input.value = ''
  if (files.length === 0) return

  const remain = Math.max(0, props.maxCount - props.modelValue.length)
  const withinCount = files.slice(0, remain)
  const overflow = files.slice(withinCount.length)

  const maxBytes = props.maxSizeMb * 1024 * 1024
  const withinSize = withinCount.filter((file) => file.size <= maxBytes)
  const oversize = withinCount.filter((file) => file.size > maxBytes)

  const exceeded = [...overflow, ...oversize]
  if (exceeded.length > 0) {
    emit('exceed', exceeded)
  }

  if (withinSize.length === 0) return

  const next = [...props.modelValue]
  for (const file of withinSize) {
    try {
      if (props.request) {
        uploading.value = true
        const item = await props.request(file)
        next.push(item)
        emit('success', item)
      } else {
        next.push({ fileName: file.name, fileSize: file.size })
      }
    } catch (error) {
      emit('error', error, file)
    } finally {
      uploading.value = false
    }
  }

  if (next.length !== props.modelValue.length) {
    emit('update:modelValue', next)
    emit('change', next)
  }
}

function remove(file: UploadFileItem, index: number) {
  const next = props.modelValue.filter((_, current) => current !== index)
  emit('update:modelValue', next)
  emit('change', next)
  emit('remove', file)
}
</script>

<template>
  <div class="yd-upload">
    <div v-if="!disabled" class="yd-upload__trigger">
      <button type="button" class="yd-btn yd-btn--sm" :disabled="uploading" @click="pick">
        {{ uploading ? '上传中…' : '选择文件' }}
      </button>
      <span class="yd-upload__hint">
        最多 {{ maxCount }} 个，单文件不超过 {{ maxSizeMb }} MB
      </span>
      <input
        ref="inputRef"
        class="yd-upload__input"
        type="file"
        :accept="accept || undefined"
        :multiple="multiple"
        @change="handleChange"
      />
    </div>

    <ul v-if="modelValue.length > 0" class="yd-upload__list">
      <li v-for="(file, index) in modelValue" :key="`${file.fileId ?? file.fileName}-${index}`" class="yd-upload__item">
        <a v-if="file.url" class="yd-upload__name" :href="file.url" target="_blank" rel="noopener">{{ file.fileName }}</a>
        <span v-else class="yd-upload__name">{{ file.fileName }}</span>
        <span class="yd-upload__size">{{ formatSize(file.fileSize) }}</span>
        <button
          v-if="!disabled"
          type="button"
          class="yd-upload__remove"
          aria-label="移除"
          @click="remove(file, index)"
        >
          ×
        </button>
      </li>
    </ul>

    <p v-if="tip" class="yd-upload__tip">{{ tip }}</p>
  </div>
</template>

<style scoped>
.yd-upload {
  display: flex;
  flex-direction: column;
  gap: 8px;
  width: 100%;
}

.yd-upload__trigger {
  display: flex;
  align-items: center;
  gap: 10px;
}

.yd-upload__hint,
.yd-upload__tip {
  color: var(--yd-text-tertiary);
  font-size: 12px;
}

.yd-upload__input {
  display: none;
}

.yd-upload__list {
  display: flex;
  flex-direction: column;
  gap: 4px;
  margin: 0;
  padding: 0;
  list-style: none;
}

.yd-upload__item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 8px;
  border: 1px solid var(--yd-border-light);
  border-radius: var(--yd-radius);
  background: var(--yd-bg-subtle);
}

.yd-upload__name {
  flex: 1;
  overflow: hidden;
  color: var(--yd-text-primary);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.yd-upload__size {
  color: var(--yd-text-tertiary);
  font-size: 12px;
}

.yd-upload__remove {
  border: none;
  background: transparent;
  color: var(--yd-text-tertiary);
  font-size: 14px;
  line-height: 1;
  cursor: pointer;
}

.yd-upload__remove:hover {
  color: var(--yd-danger);
}
</style>
