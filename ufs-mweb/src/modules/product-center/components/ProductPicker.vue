<script setup lang="ts">
// [新增] 契约要求 · 产品选择器（模块内共享）
// 用途：P20 生命周期 / P22 产品参数 / P11 续作规则 等需要选择单个产品的场景
// 语义：
//   - 单选：v-model 为 productId
//   - 从 GET /products/page 拉取（pageSize=200）
//   - 支持后端返回列表（若为空则显示"暂无产品"）
import { computed, onMounted, ref } from 'vue'
import { productApi } from '@/modules/product-center/api/product-center'
import type { Product, ProductPageQuery } from '@/modules/product-center/types/product'
import type { AppError } from '@/types/api'

interface Props {
  modelValue?: string
  placeholder?: string
  disabled?: boolean
  /** 后端筛选条件（可选） */
  filter?: Partial<ProductPageQuery>
}

const props = withDefaults(defineProps<Props>(), {
  modelValue: '',
  placeholder: '请选择产品',
  disabled: false,
  filter: undefined,
})

const emit = defineEmits<{
  (e: 'update:modelValue', v: string): void
  (e: 'change', product: Product | null): void
}>()

const products = ref<Product[]>([])
const loading = ref(false)
const error = ref<AppError | null>(null)

async function load() {
  loading.value = true
  error.value = null
  try {
    const res = await productApi.page({
      pageNum: '1',
      pageSize: '200',
      ...props.filter,
    })
    products.value = res.records ?? []
  } catch (e) {
    error.value = e as AppError
    products.value = []
  } finally {
    loading.value = false
  }
}

onMounted(load)

const selectedProduct = computed<Product | null>(
  () => products.value.find((p) => p.id === props.modelValue) ?? null,
)

function onChange(e: Event) {
  const v = (e.target as HTMLSelectElement).value
  emit('update:modelValue', v)
  emit('change', products.value.find((p) => p.id === v) ?? null)
}
</script>

<template>
  <div class="au-product-picker" :class="{ 'is-disabled': disabled }">
    <select class="au-product-picker__select" :value="modelValue" :disabled="disabled || loading" @change="onChange">
      <option value="">{{ loading ? '加载中…' : error ? '加载失败' : placeholder }}</option>
      <option v-for="p in products" :key="p.id" :value="p.id">
        {{ p.productName }}（{{ p.productCode }}）
      </option>
    </select>
    <span v-if="selectedProduct" class="au-product-picker__meta">
      {{ selectedProduct.productCode }}
    </span>
  </div>
</template>

<style scoped>
.au-product-picker {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 240px;
}

.au-product-picker.is-disabled {
  opacity: 0.6;
}

.au-product-picker__select {
  flex: 1;
  height: 34px;
  padding: 0 12px;
  font-size: 13px;
  color: var(--text-primary, #23202e);
  background: var(--bg-panel, #fff);
  border: 1px solid var(--border, rgba(124, 92, 220, 0.16));
  border-radius: var(--radius-input, 7px);
  outline: none;
  cursor: pointer;
  font-family: inherit;
  transition: border-color 0.18s, box-shadow 0.18s;
}

.au-product-picker__select:focus {
  border-color: var(--primary, #6c5ce7);
  box-shadow: 0 0 0 3px var(--primary-ring, rgba(108, 92, 231, 0.12));
}

.au-product-picker__select:disabled {
  cursor: not-allowed;
}

.au-product-picker__meta {
  font-size: 11px;
  color: var(--text-tertiary, #8a8699);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
</style>
