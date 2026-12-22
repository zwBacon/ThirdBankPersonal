<template>
  <div class="helper-card">
    <div class="helper-title"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"
        stroke-linecap="round" stroke-linejoin="round">
        <path d="M12 3l7 3v5c0 4.5-3 7.6-7 9-4-1.4-7-4.5-7-9V6l7-3z" />
        <path d="M9.2 12l2 2 3.6-3.8" />
      </svg>系统状态</div>
    <div class="status-list">
      <div class="status-item"><span class="dot green"></span><span class="s-label">核心交易系统</span><span
          class="s-badge">正常运行</span></div>
      <div class="status-item"><span class="dot green"></span><span class="s-label">存款服务</span><span
          class="s-badge">正常运行</span></div>
      <div class="status-item"><span class="dot yellow"></span><span class="s-label">报表引擎</span><span class="s-badge">延迟
          2min</span></div>
      <div class="status-item"><span class="dot blue"></span><span class="s-label">消息网关</span><span
          class="s-badge">维护中</span></div>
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

/* 硬约束 2：hover 只加深 border + ring，不做位移 */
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

.status-list {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.status-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 4px;
  font-size: 11.5px;
  color: var(--text-primary);
}

.dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  flex-shrink: 0;
}

.dot.green {
  background: var(--success);
}

.dot.yellow {
  background: var(--warning);
}

.dot.blue {
  background: var(--info);
}

.s-label {
  flex: 1;
}

.s-badge {
  font-size: 10px;
  color: var(--text-tertiary);
  background: var(--bg-subtle);
  padding: 2px 7px;
  border-radius: 999px;
  border: 1px solid var(--border);
}
</style>
