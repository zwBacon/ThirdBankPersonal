<script setup lang="ts">
import { useMessage } from '@/composables/useMessage'
const { info: showToast } = useMessage()
</script>
<template>
  <div class="helper-card">
    <div class="helper-title"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"
        stroke-linecap="round" stroke-linejoin="round">
        <path d="M13 2.8L5.4 13.2h5.4L10 21.2l7.6-10.4h-5.4L13 2.8z" />
      </svg>快捷操作</div>
    <div class="quick-actions">
      <button class="q-btn" @click="showToast('打开「新建存款」向导')"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor"
          stroke-width="1.5" stroke-linecap="round">
          <circle cx="12" cy="12" r="9" />
          <path d="M12 8v8M8 12h8" />
        </svg>新建存款</button>
      <button class="q-btn" @click="showToast('进入「生成报表」流程')"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor"
          stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round">
          <path d="M14 3H7.5A2.5 2.5 0 0 0 5 5.5v13A2.5 2.5 0 0 0 7.5 21h9a2.5 2.5 0 0 0 2.5-2.5V8L14 3z" />
          <path d="M14 3v5H19" />
        </svg>生成报表</button>
      <button class="q-btn" @click="showToast('打开「添加客户」表单')"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor"
          stroke-width="1.5" stroke-linecap="round">
          <circle cx="10" cy="8.5" r="3.5" />
          <path d="M4 19.5a6 6 0 0 1 12 0" />
          <path d="M18 11v6M15 14h6" />
        </svg>添加客户</button>
      <button class="q-btn" @click="showToast('打开「系统设置」')"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor"
          stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round">
          <circle cx="12" cy="12" r="3.1" />
          <path d="M12 2.9v2.4M12 18.7v2.4M2.9 12h2.4M18.7 12h2.4" />
        </svg>系统设置</button>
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

.quick-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 2px;
}

.q-btn {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 7px 11px;
  background: var(--bg-subtle);
  border-radius: 8px;
  font-size: 11px;
  font-weight: 500;
  color: var(--text-primary);
  border: 1px solid var(--border);
  transition: all .2s;
  flex: 1 0 calc(50% - 3px);
  min-width: 90px;
  cursor: pointer;
}

.q-btn svg {
  width: 12px;
  height: 12px;
  color: var(--primary);
  flex-shrink: 0;
}

.q-btn:hover {
  background: var(--primary-soft);
  color: var(--primary);
  border-color: var(--border-strong);
}
</style>
