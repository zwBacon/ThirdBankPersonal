<script setup lang="ts">
/**
 * 产品中心 · 公共底座 · 参数管理。
 * 复用配置中心参数管理页面，按 module_code=PRODUCT 调用平台能力接口。
 */
import ParamPage from '@/configservice/views/platform/param.vue'
</script>

<template>
  <ParamPage module-code="PRODUCT" :show-module-select="false" />
</template>
