<script setup lang="ts">
import { useRouter } from 'vue-router'

const router = useRouter()
</script>

<template>
  <div class="yd-missing">
    <h1 class="yd-missing__code">404</h1>
    <p class="yd-missing__title">页面不存在</p>
    <p class="yd-missing__desc">访问的地址未注册，请检查链接是否正确。</p>
    <button type="button" class="yd-btn yd-btn--primary" @click="router.replace('/home')">返回工作台</button>
  </div>
</template>

<style scoped>
.yd-missing {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
  height: 100%;
  padding: 32px;
  text-align: center;
}

.yd-missing__code {
  color: var(--yd-text-tertiary);
  font-size: 56px;
  font-weight: 700;
  line-height: 1;
}

.yd-missing__title {
  font-size: 16px;
  font-weight: 600;
}

.yd-missing__desc {
  color: var(--yd-text-secondary);
  font-size: 13px;
}
</style>
