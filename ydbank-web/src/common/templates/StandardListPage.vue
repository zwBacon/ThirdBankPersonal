<script setup lang="ts">
import YdEmpty from '@/common/components/YdEmpty.vue'
import YdLoading from '@/common/components/YdLoading.vue'
import YdPagination from '@/common/components/YdPagination.vue'
import type { StandardListPageEmits, StandardListPageProps } from './types'

/**
 * 标准列表页模板：查询区 + 操作区 + 表格 + 分页。
 *
 * 插槽：
 * - query          查询条件（栅格内容）
 * - query-actions  查询按钮组（默认查询 / 重置）
 * - actions        表格上方操作区（新增、批量操作等）
 * - table          表格内容
 */
withDefaults(defineProps<StandardListPageProps>(), {
  title: '',
  total: 0,
  pageNum: 1,
  pageSize: 10,
  pageSizes: () => [10, 20, 50, 100],
  loading: false,
  showPagination: true,
})

const emit = defineEmits<StandardListPageEmits>()

function handlePageChange(pageNum: number, pageSize: number) {
  emit('page-change', pageNum, pageSize)
}
</script>

<template>
  <div class="yd-list-page">
    <section v-if="$slots.query" class="yd-list-page__query yd-card">
      <div class="yd-list-page__query-fields">
        <slot name="query" />
      </div>
      <div class="yd-list-page__query-actions">
        <slot name="query-actions">
          <button type="button" class="yd-btn yd-btn--primary" @click="emit('search')">查询</button>
          <button type="button" class="yd-btn" @click="emit('reset')">重置</button>
        </slot>
      </div>
    </section>

    <section class="yd-list-page__toolbar">
      <h3 v-if="title" class="yd-list-page__title">{{ title }}</h3>
      <div class="yd-list-page__actions">
        <slot name="actions" />
      </div>
    </section>

    <section class="yd-list-page__table yd-card">
      <YdLoading :loading="loading">
        <slot name="table" />
        <YdEmpty v-if="$slots.empty" class="yd-list-page__empty">
          <slot name="empty" />
        </YdEmpty>
      </YdLoading>
    </section>

    <YdPagination
      v-if="showPagination"
      :page-num="pageNum"
      :page-size="pageSize"
      :total="total"
      :page-sizes="pageSizes"
      @update:page-num="emit('update:pageNum', $event)"
      @update:page-size="emit('update:pageSize', $event)"
      @change="handlePageChange"
    />
  </div>
</template>

<style scoped>
.yd-list-page {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.yd-list-page__query {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  gap: 12px;
  padding: 14px 16px;
}

.yd-list-page__query-fields {
  display: grid;
  flex: 1;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 12px;
  min-width: 0;
}

.yd-list-page__query-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.yd-list-page__toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.yd-list-page__title {
  font-size: 14px;
  font-weight: 600;
}

.yd-list-page__actions {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-left: auto;
}

.yd-list-page__table {
  padding: 4px 0;
  overflow-x: auto;
}

.yd-list-page__empty {
  padding: 32px 0;
}
</style>
