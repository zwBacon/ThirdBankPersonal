<script setup lang="ts">
import { computed } from 'vue'

export interface Tier {
  tierStart: number
  tierEnd: number | null
  rate: number
}

const props = withDefaults(
  defineProps<{
    disabled?: boolean
  }>(),
  {
    disabled: false,
  },
)

const tiers = defineModel<Tier[]>('tiers', { required: true })

function addTier() {
  if (props.disabled) return
  const last = tiers.value[tiers.value.length - 1]
  tiers.value.push({
    tierStart: last?.tierEnd ?? 0,
    tierEnd: null,
    rate: last?.rate ?? 0,
  })
}

function removeTier(index: number) {
  if (props.disabled) return
  tiers.value.splice(index, 1)
}

const total = computed(() => tiers.value.length)
</script>

<template>
  <div class="tier-table">
    <div class="tier-head">
      <span class="tier-col idx">#</span>
      <span class="tier-col">起始金额（含）</span>
      <span class="tier-col">结束金额（不含）</span>
      <span class="tier-col">年化利率（%）</span>
      <span class="tier-col op">操作</span>
    </div>
    <div v-if="total === 0" class="tier-empty">暂无阶梯，点击下方按钮添加第一档</div>
    <div v-for="(t, i) in tiers" :key="i" class="tier-row">
      <span class="tier-col idx num">{{ i + 1 }}</span>
      <div class="tier-col">
        <input v-model.number="t.tierStart" type="number" class="tier-input" :disabled="disabled" />
      </div>
      <div class="tier-col">
        <input v-if="t.tierEnd !== null" v-model.number="t.tierEnd" type="number" class="tier-input"
          :disabled="disabled" />
        <span v-else class="tier-infinite">无上限</span>
      </div>
      <div class="tier-col">
        <input v-model.number="t.rate" type="number" step="0.01" class="tier-input" :disabled="disabled" />
      </div>
      <div class="tier-col op">
        <button class="tier-del" title="删除" :disabled="disabled" @click="removeTier(i)">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round">
            <path d="M3 6h18M8 6V4a1 1 0 0 1 1-1h6a1 1 0 0 1 1 1v2M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6" />
          </svg>
        </button>
      </div>
    </div>
    <button class="tier-add" :disabled="disabled" @click="addTier">
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round">
        <path d="M12 5v14M5 12h14" />
      </svg>
      添加阶梯
    </button>
  </div>
</template>

<style scoped>
.tier-table {
  border: 1px solid var(--border);
  border-radius: var(--radius-input);
  overflow: hidden;
  background: var(--bg-panel);
}

.tier-head,
.tier-row {
  display: grid;
  grid-template-columns: 40px 1fr 1fr 1fr 56px;
  align-items: center;
  gap: 10px;
  padding: 9px 14px;
}

.tier-head {
  background: var(--bg-subtle);
  font-size: 10.5px;
  font-weight: 600;
  color: var(--text-tertiary);
  text-transform: uppercase;
  letter-spacing: 0.3px;
}

.tier-row {
  border-top: 1px solid var(--border);
}

.tier-col.idx {
  color: var(--text-tertiary);
  font-size: 11.5px;
}

.tier-col.op {
  text-align: center;
}

.num {
  font-variant-numeric: tabular-nums;
}

.tier-input {
  width: 100%;
  height: 30px;
  padding: 0 10px;
  font-size: 12px;
  color: var(--text-primary);
  background: var(--bg-panel);
  border: 1px solid var(--border);
  border-radius: 6px;
  outline: none;
  transition: border-color var(--transition);
}

.tier-input:focus {
  border-color: var(--primary);
}

.tier-input:disabled {
  background: var(--bg-subtle);
  cursor: not-allowed;
}

.tier-infinite {
  font-size: 11.5px;
  color: var(--text-tertiary);
  font-style: italic;
}

.tier-empty {
  padding: 24px;
  text-align: center;
  font-size: 11.5px;
  color: var(--text-tertiary);
}

.tier-del {
  width: 26px;
  height: 26px;
  border-radius: 6px;
  display: inline-grid;
  place-items: center;
  color: var(--text-tertiary);
  background: none;
  border: none;
  cursor: pointer;
  transition: all var(--transition);
}

.tier-del svg {
  width: 13px;
  height: 13px;
}

.tier-del:hover:not(:disabled) {
  background: var(--danger-soft);
  color: var(--danger);
}

.tier-del:disabled {
  cursor: not-allowed;
  opacity: 0.4;
}

.tier-add {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  width: 100%;
  padding: 10px;
  font-size: 12px;
  font-weight: 500;
  color: var(--primary);
  background: var(--primary-soft);
  border: none;
  border-top: 1px dashed var(--border-strong);
  cursor: pointer;
  transition: background var(--transition);
}

.tier-add svg {
  width: 13px;
  height: 13px;
}

.tier-add:hover:not(:disabled) {
  background: rgba(107, 63, 191, 0.15);
}

.tier-add:disabled {
  cursor: not-allowed;
  opacity: 0.5;
}

/* 打印：白底黑字（硬约束 3） */
@media print {
  .tier-table {
    border-color: #ccc !important;
  }

  .tier-input {
    background: #fff !important;
    border-color: #ccc !important;
  }

  .tier-add,
  .tier-del {
    display: none !important;
  }

  .tier-head {
    background: #f5f5f5 !important;
    color: #000 !important;
  }

  .tier-col.idx,
  .tier-infinite,
  .tier-empty {
    color: #000 !important;
  }
}
</style>
