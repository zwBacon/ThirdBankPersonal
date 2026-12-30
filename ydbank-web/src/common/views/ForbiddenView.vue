<script setup lang="ts">
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()

const blockedPath = typeof route.query.path === 'string' ? route.query.path : ''
</script>

<template>
  <div class="yd-error">
    <h1 class="yd-error__code">403</h1>
    <p class="yd-error__title">无权访问该页面</p>
    <p class="yd-error__desc">
      当前账号未被授权访问{{ blockedPath ? `「${blockedPath}」` : '该页面' }}，或该页面不存在。
      如需开通，请联系系统管理员分配对应菜单权限。
    </p>
    <div class="yd-error__actions">
      <button type="button" class="yd-btn yd-btn--primary" @click="router.replace('/home')">返回工作台</button>
    </div>
  </div>
</template>

<style scoped>
.yd-error {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
  height: 100%;
  padding: 32px;
  text-align: center;
}

.yd-error__code {
  color: var(--yd-danger);
  font-size: 56px;
  font-weight: 700;
  line-height: 1;
}

.yd-error__title {
  font-size: 16px;
  font-weight: 600;
}

.yd-error__desc {
  max-width: 520px;
  color: var(--yd-text-secondary);
  font-size: 13px;
  line-height: 1.7;
}

.yd-error__actions {
  display: flex;
  gap: 8px;
  margin-top: 8px;
}
</style>
