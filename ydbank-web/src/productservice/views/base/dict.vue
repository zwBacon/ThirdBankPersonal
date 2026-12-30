<script setup lang="ts">
/**
 * 产品中心 · 公共底座 · 字典管理。
 * 复用配置中心字典管理页面，按 module_code=PRODUCT 调用平台能力接口。
 */
import DictPage from '@/configservice/views/platform/dict.vue'
</script>

<template>
  <DictPage module-code="PRODUCT" :show-module-select="false" />
</template>
