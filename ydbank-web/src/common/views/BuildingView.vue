<script setup lang="ts">
import { useRoute } from 'vue-router'

const route = useRoute()
</script>

<template>
  <div class="yd-building">
    <h1 class="yd-building__title">{{ route.meta.title || '功能建设中' }}</h1>
    <p class="yd-building__desc">
      该功能尚未启用，菜单已按完整功能树注册并保留权限位，
      建设完成后无需调整授权即可访问（《系统概述》2.3）。
    </p>
  </div>
</template>

<style scoped>
.yd-building {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
  min-height: 320px;
  padding: 40px;
  border: 1px dashed var(--yd-border);
  border-radius: var(--yd-radius-lg);
  background: var(--yd-bg-panel);
  text-align: center;
}

.yd-building__title {
  font-size: 16px;
  font-weight: 600;
}

.yd-building__desc {
  max-width: 520px;
  color: var(--yd-text-secondary);
  font-size: 13px;
  line-height: 1.7;
}
</style>
