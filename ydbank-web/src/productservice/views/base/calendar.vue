<script setup lang="ts">
/**
 * 产品中心 · 公共底座 · 工作日管理。
 * 复用配置中心工作日管理页面，按 module_code=PRODUCT 维护独立日历。
 */
import CalendarPage from '@/configservice/views/platform/calendar.vue'
</script>

<template>
  <CalendarPage module-code="PRODUCT" :show-module-select="false" />
</template>
