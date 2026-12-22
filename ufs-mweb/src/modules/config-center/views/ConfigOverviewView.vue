<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { configApi } from '../api'
import '../config.css'

const loading = ref(true)
const stats = ref({
  apps: 0,
  orgs: 0,
  depts: 0,
  roles: 0,
  users: 0,
  dictTypes: 0,
  pagePermissions: 0,
  apiPermissions: 0,
})

async function load() {
  loading.value = true
  try {
    const [apps, orgs, depts, roles, users, dictTypes, pages, apis] = await Promise.all([
      configApi.apps(),
      configApi.orgs(),
      configApi.depts(),
      configApi.roles(),
      configApi.userPage({ pageNum: 1, pageSize: 1 }),
      configApi.dictTypes(),
      configApi.permissionPage({ pageNum: 1, pageSize: 1, permissionType: 'PAGE' }),
      configApi.permissionPage({ pageNum: 1, pageSize: 1, permissionType: 'API' }),
    ])
    stats.value = {
      apps: apps.length,
      orgs: orgs.length,
      depts: depts.length,
      roles: roles.length,
      users: Number(users.total),
      dictTypes: dictTypes.length,
      pagePermissions: Number(pages.total),
      apiPermissions: Number(apis.total),
    }
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="cfg-page">
    <div class="cfg-head">
      <div>
        <h2 class="cfg-title">配置概览</h2>
        <div class="cfg-sub">菜单与权限为服务启动扫描结果，机构 / 部门 / 角色 / 用户为初始化脚本与人工维护数据</div>
      </div>
      <button class="cfg-btn" :disabled="loading" @click="load">刷新</button>
    </div>

    <div class="cfg-overview">
      <div class="cfg-stat">
        <div class="label">业务中心</div>
        <div class="value">{{ stats.apps }}</div>
      </div>
      <div class="cfg-stat">
        <div class="label">机构</div>
        <div class="value">{{ stats.orgs }}</div>
      </div>
      <div class="cfg-stat">
        <div class="label">部门</div>
        <div class="value">{{ stats.depts }}</div>
      </div>
      <div class="cfg-stat">
        <div class="label">角色</div>
        <div class="value">{{ stats.roles }}</div>
      </div>
      <div class="cfg-stat">
        <div class="label">用户</div>
        <div class="value">{{ stats.users }}</div>
      </div>
      <div class="cfg-stat">
        <div class="label">字典类型</div>
        <div class="value">{{ stats.dictTypes }}</div>
      </div>
      <div class="cfg-stat">
        <div class="label">页面权限（扫描）</div>
        <div class="value">{{ stats.pagePermissions }}</div>
      </div>
      <div class="cfg-stat">
        <div class="label">接口权限（扫描）</div>
        <div class="value">{{ stats.apiPermissions }}</div>
      </div>
    </div>

    <div class="cfg-card">
      <table class="cfg-table">
        <thead>
          <tr>
            <th>能力</th>
            <th>说明</th>
          </tr>
        </thead>
        <tbody>
          <tr>
            <td>多业务中心</td>
            <td>平台 / 产品 / 存款 / 营销 / 监管报送 / 配置 / 披露调度，菜单、部门、角色、权限均按 app_code 隔离</td>
          </tr>
          <tr>
            <td>菜单扫描</td>
            <td>服务启动时读取 menu-manifest.json 生成菜单与页面权限，清单移除的菜单自动置为停用</td>
          </tr>
          <tr>
            <td>接口权限扫描</td>
            <td>服务启动时扫描 Spring MVC 映射，写入 aurum_permission（type=API），无需人工维护</td>
          </tr>
          <tr>
            <td>字典分库</td>
            <td>LOCAL 字典值保存在配置中心库；REMOTE 字典值保存在产品/存款等业务库，配置中心只登记类型</td>
          </tr>
          <tr>
            <td>初始化</td>
            <td>超级管理员 AurumMG，机构 / 部门 / 角色 / 用户由 sql/02 初始化，启动扫描幂等补齐</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>
