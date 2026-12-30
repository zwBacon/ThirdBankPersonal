<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { authApi } from '@/iamservice/api/auth'
import { useUserStore } from '@/common/stores/user'
import { usePermissionStore } from '@/common/stores/permission'
import { firstMenuPath, registerMenuRoutes } from '@/common/router/dynamic'
import type { CaptchaResult } from '@/common/api/types'
import { message } from '@/common/utils/message'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const permissionStore = usePermissionStore()

const form = reactive({
  username: '',
  password: '',
  captchaCode: '',
})

const captcha = ref<CaptchaResult | null>(null)
const loading = ref(false)

async function loadCaptcha() {
  captcha.value = await authApi.captcha()
}

onMounted(loadCaptcha)

async function handleSubmit() {
  if (!form.username || !form.password) {
    message.warning('请输入用户名与密码')
    return
  }

  loading.value = true
  try {
    const result = await userStore.login({
      username: form.username,
      password: form.password,
      captchaKey: captcha.value?.captchaKey,
      captchaCode: form.captchaCode,
      deviceType: 'WEB',
    })

    permissionStore.setMenus(result.menus)

    // 首登受限令牌：仅可访问改密页
    if (result.firstLogin || result.restricted) {
      message.warning('首次登录须先修改密码')
      await router.replace({ name: 'change-password' })
      return
    }

    const names = registerMenuRoutes(router, result.menus)
    permissionStore.markRegistered(names)

    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : ''
    await router.replace(redirect || firstMenuPath(result.menus) || '/home')
  } catch {
    form.captchaCode = ''
    await loadCaptcha()
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="yd-login">
    <form class="yd-login__panel yd-card" @submit.prevent="handleSubmit">
      <h1 class="yd-login__title">云盾银行核心业务系统</h1>
      <p class="yd-login__subtitle">统一认证登录</p>

      <label class="yd-field">
        <span class="yd-field__label">用户名</span>
        <input v-model.trim="form.username" class="yd-control" type="text" autocomplete="username" placeholder="请输入用户名" />
      </label>

      <label class="yd-field">
        <span class="yd-field__label">密码</span>
        <input
          v-model="form.password"
          class="yd-control"
          type="password"
          autocomplete="current-password"
          placeholder="请输入密码"
        />
      </label>

      <label class="yd-field">
        <span class="yd-field__label">验证码</span>
        <span class="yd-login__captcha">
          <input
            v-model.trim="form.captchaCode"
            class="yd-control"
            type="text"
            maxlength="4"
            placeholder="请输入验证码"
          />
          <button type="button" class="yd-login__captcha-image" title="点击刷新验证码" @click="loadCaptcha">
            <img v-if="captcha" :src="captcha.captchaImage" alt="图形验证码" />
          </button>
        </span>
      </label>

      <button type="submit" class="yd-btn yd-btn--primary yd-btn--lg yd-login__submit" :disabled="loading">
        {{ loading ? '登录中…' : '登录' }}
      </button>
    </form>
  </div>
</template>

<style scoped>
.yd-login {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%;
  background: linear-gradient(135deg, #10243f 0%, #1f4675 100%);
}

.yd-login__panel {
  display: flex;
  flex-direction: column;
  gap: 14px;
  width: 360px;
  padding: 28px 28px 24px;
}

.yd-login__title {
  font-size: 18px;
  font-weight: 600;
}

.yd-login__subtitle {
  margin-bottom: 6px;
  color: var(--yd-text-tertiary);
  font-size: 12px;
}

.yd-login__captcha {
  display: flex;
  gap: 8px;
}

.yd-login__captcha-image {
  flex: none;
  width: 108px;
  height: var(--yd-control-height);
  padding: 0;
  overflow: hidden;
  border: 1px solid var(--yd-border);
  border-radius: var(--yd-radius);
  background: var(--yd-bg-panel);
  cursor: pointer;
}

.yd-login__captcha-image img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.yd-login__submit {
  margin-top: 6px;
}
</style>
