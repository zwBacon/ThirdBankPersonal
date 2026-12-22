<script setup lang="ts">
function toggleTodo(e: Event) {
  const item = (e.target as HTMLElement).closest('.todo-item')
  if (item) {
    const cb = item.querySelector('.checkbox')
    const txt = item.querySelector('.todo-text')
    if (cb) cb.classList.toggle('checked')
    if (txt) txt.classList.toggle('done')
  }
}
</script>
<template>
  <div class="helper-card">
    <div class="helper-title"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"
        stroke-linecap="round" stroke-linejoin="round">
        <rect x="4" y="4" width="16" height="17" rx="2.4" />
        <path d="M9.5 4.3V3.8A1.3 1.3 0 0 1 10.8 2.5h2.4a1.3 1.3 0 0 1 1.3 1.3v.5" />
        <path d="M9 11.6l2 2 3.6-4" />
      </svg>待办任务</div>
    <div class="todo-list" @click="toggleTodo">
      <div class="todo-item"><span class="checkbox checked"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor"
            stroke-width="3" stroke-linecap="round" stroke-linejoin="round">
            <path d="M5 12l4.5 4.5L19 7" />
          </svg></span><span class="todo-text done">审核大额存单申请 #1289</span><span class="todo-priority p-low">低</span>
      </div>
      <div class="todo-item"><span class="checkbox"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor"
            stroke-width="3" stroke-linecap="round" stroke-linejoin="round">
            <path d="M5 12l4.5 4.5L19 7" />
          </svg></span><span class="todo-text">审批月度存款报表</span><span class="todo-priority p-high">高</span></div>
      <div class="todo-item"><span class="checkbox"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor"
            stroke-width="3" stroke-linecap="round" stroke-linejoin="round">
            <path d="M5 12l4.5 4.5L19 7" />
          </svg></span><span class="todo-text">配置新产品利率参数</span><span class="todo-priority p-medium">中</span></div>
    </div>
  </div>
</template>
<style scoped>
.helper-card {
  background: var(--bg-panel);
  border-radius: 11px;
  padding: 15px 17px;
  border: 1px solid var(--border);
  transition: border-color var(--transition), box-shadow var(--transition);
}

.helper-card:hover {
  border-color: var(--border-strong);
  box-shadow: 0 0 0 1px var(--border-ring);
}

.helper-title {
  font-size: 12px;
  font-weight: 600;
  color: var(--text-primary);
  margin-bottom: 11px;
  display: flex;
  align-items: center;
  gap: 6px;
}

.helper-title svg {
  width: 13px;
  height: 13px;
  color: var(--primary);
}

.todo-list {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.todo-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 7px 5px;
  border-radius: 6px;
  font-size: 11.5px;
  color: var(--text-primary);
  cursor: pointer;
  transition: background .2s;
}

.todo-item:hover {
  background: var(--primary-soft);
}

.checkbox {
  width: 14px;
  height: 14px;
  border-radius: 4px;
  border: 2px solid var(--border-strong);
  flex-shrink: 0;
  display: grid;
  place-items: center;
  transition: all .2s;
  color: #fff;
}

.checkbox.checked {
  background: var(--primary);
  border-color: var(--primary);
}

.checkbox svg {
  width: 8px;
  height: 8px;
  opacity: 0;
  transition: opacity .2s;
}

.checkbox.checked svg {
  opacity: 1;
}

.todo-text.done {
  text-decoration: line-through;
  color: var(--text-tertiary);
}

.todo-priority {
  font-size: 9px;
  font-weight: 700;
  padding: 2px 7px;
  border-radius: 999px;
  margin-left: auto;
}

.p-high {
  background: var(--danger-soft);
  color: var(--danger);
}

.p-medium {
  background: var(--warning-soft);
  color: var(--warning);
}

.p-low {
  background: var(--success-soft);
  color: var(--success);
}
</style>
