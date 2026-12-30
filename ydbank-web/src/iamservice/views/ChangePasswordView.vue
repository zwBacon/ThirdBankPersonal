<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { authApi } from '@/iamservice/api/auth'
import { useUserStore } from '@/common/stores/user'
import { message } from '@/common/utils/message'

/**
 * 首登改密 / 自助改密。
 * 密码策略（《安全》6）：8-20 位，包含大写字母、小写字母、数字、符号，且不得与用户名相同。
 */
const router = useRouter()
const userStore = useUserStore()

const form = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: '',
})

const loading = ref(false)

const PASSWORD_PATTERN = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[^A-Za-z0-9]).{8,20}$/

function validate(): string {
  const username = userStore.user?.username ?? ''
  if (!form.oldPassword) return '请输入原密码'
  if (!form.newPassword) return '请输入新密码'
  if (!PASSWORD_PATTERN.test(form.newPassword)) {
    return '新密码须为 8-20 位，且包含大写字母、小写字母、数字与符号'
  }
  if (form.newPassword === username) return '新密码不得与用户名相同'
  if (form.newPassword !== form.confirmPassword) return '两次输入的新密码不一致'
  return ''
}

async function handleSubmit() {
  const error = validate()
  if (error) {
    message.warning(error)
    return
  }

  loading.value = true
  try {
    await authApi.changePassword({
      username: userStore.user?.username ?? '',
      oldPassword: form.oldPassword,
      newPassword: form.newPassword,
      confirmPassword: form.confirmPassword,
    })
    message.success('密码修改成功，请使用新密码重新登录')
    userStore.reset()
    await router.replace({ name: 'login' })
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="yd-password">
    <form class="yd-password__panel yd-card" @submit.prevent="handleSubmit">
      <h1 class="yd-password__title">修改密码</h1>
      <p class="yd-password__desc">
        {{ userStore.firstLogin ? '首次登录须修改初始密码后方可使用系统。' : '为保障账号安全，请定期更换密码。' }}
      </p>

      <label class="yd-field">
        <span class="yd-field__label">原密码</span>
        <input v-model="form.oldPassword" class="yd-control" type="password" autocomplete="current-password" />
      </label>

      <label class="yd-field">
        <span class="yd-field__label">新密码</span>
        <input v-model="form.newPassword" class="yd-control" type="password" autocomplete="new-password" />
        <span class="yd-field__desc">8-20 位，包含大写字母、小写字母、数字与符号，不得与用户名相同</span>
      </label>

      <label class="yd-field">
        <span class="yd-field__label">确认新密码</span>
        <input v-model="form.confirmPassword" class="yd-control" type="password" autocomplete="new-password" />
      </label>

      <button type="submit" class="yd-btn yd-btn--primary yd-btn--lg" :disabled="loading">
        {{ loading ? '提交中…' : '提交' }}
      </button>
    </form>
  </div>
</template>

<style scoped>
.yd-password {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%;
  background: var(--yd-bg-page);
}

.yd-password__panel {
  display: flex;
  flex-direction: column;
  gap: 14px;
  width: 380px;
  padding: 26px 26px 24px;
}

.yd-password__title {
  font-size: 17px;
  font-weight: 600;
}

.yd-password__desc {
  color: var(--yd-text-tertiary);
  font-size: 12px;
  line-height: 1.6;
}
</style>
