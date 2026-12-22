<script setup lang="ts">
import { useRouter } from 'vue-router'

const router = useRouter()

function goHome() {
  router.replace('/aurum/dashboard')
}
</script>

<template>
  <div style="
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      min-height: 100vh;
      gap: 14px;
      background: linear-gradient(135deg, #e9e1f5 0%, #ded5ee 50%, #eee7f8 100%);
    ">
    <h1 style="font-size: 72px; font-weight: 800; color: #5b2d8e; margin: 0; line-height: 1">403</h1>
    <p style="font-size: 14px; color: #5a5a7a; margin: 0">抱歉，您没有权限访问该页面</p>
    <button class="au-btn-primary" style="margin-top: 12px" @click="goHome">返回驾驶舱</button>
  </div>
</template>
