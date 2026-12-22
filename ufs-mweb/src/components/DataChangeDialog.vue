<script setup lang="ts">
// [新增] 通用数据变更弹窗：展示「旧值 → 新值」
// 场景：预占编码刷新、审批状态变更、目录映射更新等
import Modal from '@/components/Modal.vue'

interface Props {
  open: boolean
  title?: string
  description?: string
  fromLabel?: string
  toLabel?: string
  oldValue?: string
  newValue?: string
  confirmText?: string
  /** 是否允许点击遮罩关闭，默认 false（需用户明确确认） */
  closeOnMask?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  title: '数据已变更',
  description: '',
  fromLabel: '变更前',
  toLabel: '变更后',
  oldValue: '',
  newValue: '',
  confirmText: '我已知晓',
  closeOnMask: false,
})

const emit = defineEmits<{
  (e: 'update:open', v: boolean): void
  (e: 'confirm'): void
}>()

function onConfirm() {
  emit('update:open', false)
  emit('confirm')
}
</script>

<template>
  <Modal :open="open" :title="title" width="480px" :show-close="false" :close-on-mask="closeOnMask"
    @update:open="(v) => emit('update:open', v)">
    <div class="change-dialog">
      <p v-if="description" class="change-dialog__desc">{{ description }}</p>

      <div class="change-dialog__compare">
        <!-- 旧值：浅灰底 + 删除线 -->
        <div class="change-dialog__side change-dialog__side--old">
          <span class="change-dialog__label">{{ fromLabel }}</span>
          <span class="change-dialog__value">{{ oldValue || '—' }}</span>
        </div>

        <!-- 箭头 -->
        <div class="change-dialog__arrow" aria-hidden="true">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"
            stroke-linejoin="round">
            <path d="M5 12h14M13 6l6 6-6 6" />
          </svg>
        </div>

        <!-- 新值：主色底 + 加粗 -->
        <div class="change-dialog__side change-dialog__side--new">
          <span class="change-dialog__label">{{ toLabel }}</span>
          <span class="change-dialog__value">{{ newValue || '—' }}</span>
        </div>
      </div>
    </div>

    <template #footer>
      <button class="au-btn-primary" type="button" @click="onConfirm">
        {{ confirmText }}
      </button>
    </template>
  </Modal>
</template>

<style scoped>
.change-dialog {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.change-dialog__desc {
  margin: 0;
  font-size: 13px;
  line-height: 1.6;
  color: var(--text-secondary, #5f5b70);
}

.change-dialog__compare {
  display: grid;
  grid-template-columns: 1fr auto 1fr;
  align-items: stretch;
  gap: 10px;
}

.change-dialog__side {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 12px 14px;
  border-radius: 8px;
  min-width: 0;
}

.change-dialog__side--old {
  background: var(--bg-subtle, #f0ecf8);
  border: 1px dashed var(--border, #eae7f0);
}

.change-dialog__side--new {
  background: var(--primary-soft, rgba(108, 92, 231, 0.08));
  border: 1px solid var(--primary-ring, rgba(108, 92, 231, 0.2));
}

.change-dialog__label {
  font-size: 11px;
  font-weight: 500;
  color: var(--text-tertiary, #8a8699);
  letter-spacing: 0.2px;
}

.change-dialog__side--new .change-dialog__label {
  color: var(--primary, #6c5ce7);
}

.change-dialog__value {
  font-size: 15px;
  font-weight: 600;
  color: var(--text-primary, #23202e);
  font-variant-numeric: tabular-nums;
  word-break: break-all;
  line-height: 1.4;
}

.change-dialog__side--old .change-dialog__value {
  color: var(--text-secondary, #5f5b70);
  text-decoration: line-through;
  text-decoration-color: rgba(95, 91, 112, 0.5);
  font-weight: 500;
}

.change-dialog__side--new .change-dialog__value {
  color: var(--primary, #6c5ce7);
  font-weight: 700;
  letter-spacing: 0.3px;
}

.change-dialog__arrow {
  display: grid;
  place-items: center;
  width: 28px;
  color: var(--primary, #6c5ce7);
  opacity: 0.6;
}

.change-dialog__arrow svg {
  width: 20px;
  height: 20px;
}

@media (max-width: 520px) {
  .change-dialog__compare {
    grid-template-columns: 1fr;
  }

  .change-dialog__arrow {
    transform: rotate(90deg);
    justify-self: center;
  }
}
</style>
