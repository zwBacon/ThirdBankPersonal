<script setup lang="ts">
import { useRouter } from 'vue-router'

const router = useRouter()
</script>

<template>
  <div class="yd-disabled">
    <h1 class="yd-disabled__code">423</h1>
    <p class="yd-disabled__title">接口已停用</p>
    <p class="yd-disabled__desc">
      当前访问的接口已在配置中心停用，网关已拦截本次请求（《菜单与权限》9.2）。
      如需恢复，请联系系统管理员在「权限管理」中重新启用。
    </p>
    <button type="button" class="yd-btn yd-btn--primary" @click="router.replace('/home')">返回工作台</button>
  </div>
</template>

<style scoped>
.yd-disabled {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
  height: 100%;
  padding: 32px;
  text-align: center;
}

.yd-disabled__code {
  color: var(--yd-warning);
  font-size: 56px;
  font-weight: 700;
  line-height: 1;
}

.yd-disabled__title {
  font-size: 16px;
  font-weight: 600;
}

.yd-disabled__desc {
  max-width: 520px;
  color: var(--yd-text-secondary);
  font-size: 13px;
  line-height: 1.7;
}
</style>
