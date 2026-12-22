<script setup lang="ts">
import { computed, ref } from 'vue'
import { authApi } from '@/api/auth'
import { message } from '@/composables/useMessage'

const emit = defineEmits<{
  'navigate-welcome': []
  'login-success': []
}>()

type StrengthLevel = 'none' | 'weak' | 'medium' | 'strong' | 'very-strong'

const username = ref('')
const password = ref('')
const rememberMe = ref(false)
const showPassword = ref(false)
const isLoading = ref(false)
const loginError = ref(false)
const shakeError = ref(false)
const loginErrorText = ref('用户名或密码错误，请重新输入')

function calcPasswordStrength(pwd: string): StrengthLevel {
  if (!pwd) return 'none'
  let score = 0
  if (pwd.length >= 6) score++
  if (pwd.length >= 10) score++
  if (/[a-z]/.test(pwd) && /[A-Z]/.test(pwd)) score++
  if (/\d/.test(pwd)) score++
  if (/[^a-zA-Z0-9]/.test(pwd)) score++
  if (score <= 1) return 'weak'
  if (score <= 2) return 'medium'
  if (score <= 3) return 'strong'
  return 'very-strong'
}

const passwordStrength = computed(() => calcPasswordStrength(password.value))

const strengthSegments = computed(() => {
  const level = passwordStrength.value
  const filled =
    level === 'weak'
      ? 1
      : level === 'medium'
        ? 2
        : level === 'strong'
          ? 3
          : level === 'very-strong'
            ? 4
            : 0
  return Array.from({ length: 4 }, (_, i) => ({
    active: i < filled,
    color:
      level === 'weak'
        ? 'weak'
        : level === 'medium'
          ? 'medium'
          : level === 'strong' || level === 'very-strong'
            ? 'strong'
            : 'none',
  }))
})

const strengthLabel = computed(() => {
  const map: Record<StrengthLevel, string> = {
    none: '',
    weak: '弱',
    medium: '中',
    strong: '强',
    'very-strong': '极强',
  }
  return map[passwordStrength.value]
})

function showLoginError(text: string) {
  loginErrorText.value = text
  loginError.value = true
  shakeError.value = true
  setTimeout(() => {
    loginError.value = false
  }, 3000)
}

async function handleLogin() {
  if (isLoading.value) return
  if (!username.value.trim()) {
    showLoginError('请输入用户名')
    return
  }
  if (!password.value) {
    showLoginError('请输入密码')
    return
  }

  isLoading.value = true
  loginError.value = false
  try {
    await authApi.login({ username: username.value.trim(), password: password.value })
    message.success('登录成功')
    emit('login-success')
  } catch (error) {
    showLoginError((error as Error).message || '用户名或密码错误，请重新输入')
  } finally {
    isLoading.value = false
  }
}

/** 联调入口：直接获取初始化超级管理员（按钮后续删除） */
async function handleDirectLogin() {
  if (isLoading.value) return
  isLoading.value = true
  loginError.value = false
  try {
    await authApi.directLogin()
    message.success('已进入超级管理员账号')
    emit('login-success')
  } catch (error) {
    showLoginError((error as Error).message || '直接登录失败')
  } finally {
    isLoading.value = false
  }
}
</script>

<template>
  <div class="page login-page">
    <button type="button" class="back-button" @click="emit('navigate-welcome')">
      <svg viewBox="0 0 24 24">
        <path d="M19 12H5M12 19l-7-7 7-7" />
      </svg>
      <span>返回首页</span>
    </button>

    <div class="login-container">
      <div class="login-header-decor"></div>
      <div class="login-icon-box">
        <svg viewBox="0 0 24 24">
          <rect x="3" y="11" width="18" height="11" rx="2" />
          <path d="M7 11V7a5 5 0 0110 0v4" />
          <circle cx="12" cy="16" r="1" fill="#7E57C2" />
        </svg>
      </div>
      <h2 class="login-title">管理员登录</h2>
      <p class="login-subtitle">请使用您的授权凭证访问系统</p>

      <div v-if="loginError" class="error-message" :class="{ show: loginError && shakeError }" role="alert"
        aria-live="assertive" @animationend="shakeError = false">
        <svg viewBox="0 0 24 24">
          <circle cx="12" cy="12" r="10" />
          <line x1="12" y1="8" x2="12" y2="12" />
          <line x1="12" y1="16" x2="12.01" y2="16" />
        </svg>
        <span>{{ loginErrorText }}</span>
      </div>

      <form @submit.prevent="handleLogin">
        <div class="form-group">
          <label class="form-label" for="username">用户名</label>
          <div class="input-wrapper">
            <input type="text" class="form-input" id="username" v-model="username" placeholder="请输入管理员账号" required />
            <div class="input-icon-box">
              <svg viewBox="0 0 24 24">
                <path d="M20 21v-2a4 4 0 00-4-4H8a4 4 0 00-4 4v2" />
                <circle cx="12" cy="7" r="4" />
              </svg>
            </div>
          </div>
        </div>
        <div class="form-group">
          <label class="form-label" for="password">密码</label>
          <div class="input-wrapper">
            <input class="form-input" id="password" v-model="password" :type="showPassword ? 'text' : 'password'"
              placeholder="请输入安全密码" required />
            <div class="input-icon-box">
              <svg viewBox="0 0 24 24">
                <rect x="3" y="11" width="18" height="11" rx="2" />
                <path d="M7 11V7a5 5 0 0110 0v4" />
              </svg>
            </div>
            <button type="button" class="password-toggle" @click="showPassword = !showPassword">
              <svg v-if="!showPassword" viewBox="0 0 24 24">
                <path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z" />
                <circle cx="12" cy="12" r="3" />
              </svg>
              <svg v-else viewBox="0 0 24 24">
                <path d="M17.94 17.94A10.07 10.07 0 0112 20c-7 0-11-8-11-8a18.45 18.45 0 015.06-5.94" />
                <path d="M9.9 4.24A9.12 9.12 0 0112 4c7 0 11 8 11 8a18.5 18.5 0 01-2.16 3.19" />
                <line x1="1" y1="1" x2="23" y2="23" />
              </svg>
            </button>
          </div>
          <div v-if="password" class="password-strength">
            <div v-for="(seg, i) in strengthSegments" :key="i" class="strength-bar"
              :class="[seg.active && `strength-bar--${seg.color}`]" />
            <span class="strength-text">{{ strengthLabel }}</span>
          </div>
        </div>
        <div class="form-options">
          <label class="checkbox-wrapper">
            <input type="checkbox" id="remember" v-model="rememberMe" />
            <div class="custom-checkbox">
              <svg viewBox="0 0 24 24">
                <polyline points="20 6 9 17 4 12" />
              </svg>
            </div>
            <span class="checkbox-label">记住登录状态</span>
          </label>
          <a href="#" class="forgot-link" @click.prevent>忘记密码？</a>
        </div>
        <div class="login-actions">
          <button type="submit" class="login-button" :disabled="isLoading">
            <span v-if="isLoading" class="login-button__spinner"></span>
            <span>{{ isLoading ? '登录中...' : '安全登录' }}</span>
          </button>
          <button type="button" class="skip-button" @click="handleDirectLogin" :disabled="isLoading">
            <svg viewBox="0 0 24 24">
              <path d="M5 12h14M13 5l7 7-7 7" />
            </svg>
            <span>直接登录（超级管理员）</span>
          </button>
        </div>
      </form>
      <div class="anti-brute">
        <svg viewBox="0 0 24 24">
          <path d="M12 2l8 4v6c0 5.25-3.5 9.75-8 11-4.5-1.25-8-5.75-8-11V6l8-4z" />
        </svg>
        <span>连续错误5次将锁定账户30分钟</span>
      </div>
    </div>

    <div class="page-footer">
      <div class="footer-badges">
        <div class="badge-item">
          <svg viewBox="0 0 24 24">
            <path d="M12 2l8 4v6c0 5.25-3.5 9.75-8 11-4.5-1.25-8-5.75-8-11V6l8-4z" />
          </svg>
          PCI DSS
        </div>
        <div class="badge-item">
          <svg viewBox="0 0 24 24">
            <path d="M12 2l8 4v6c0 5.25-3.5 9.75-8 11-4.5-1.25-8-5.75-8-11V6l8-4z" />
          </svg>
          ISO 27001
        </div>
        <div class="badge-item">
          <svg viewBox="0 0 24 24">
            <path d="M22 11.08V12a10 10 0 11-5.93-9.14" />
            <polyline points="22 4 12 14.01 9 11.01" />
          </svg>
          SOC 2
        </div>
      </div>
      <p class="footer-copyright">© 2025 云盾银行 · 极光版 | 京ICP备XXXXXXXX号</p>
    </div>
  </div>
</template>

<style scoped>
@import '@/assets/styles/variables.css';

.page {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1;
  padding: 20px;
}

.login-page {
  flex-direction: column;
  background-color: var(--bg-base);
}

.back-button {
  position: absolute;
  top: 28px;
  left: 30px;
  display: flex;
  align-items: center;
  gap: 8px;
  background: var(--glass-bg);
  backdrop-filter: var(--blur);
  -webkit-backdrop-filter: var(--blur);
  border: 1px solid var(--glass-border);
  padding: 10px 20px;
  border-radius: 30px;
  cursor: pointer;
  font-size: 13px;
  color: rgba(46, 8, 84, 0.7);
  font-family: inherit;
  font-weight: 500;
  transition: all var(--transition);
  box-shadow: var(--glass-shadow), var(--glass-inner);
}

.back-button:hover {
  border-color: rgba(126, 87, 194, 0.3);
  color: var(--primary);
}

.back-button svg {
  width: 18px;
  height: 18px;
  stroke: currentColor;
  stroke-width: 1.5;
  fill: none;
}

.login-container {
  width: 100%;
  max-width: 460px;
  padding: 44px 40px 36px;
  background: var(--glass-bg);
  backdrop-filter: var(--blur);
  -webkit-backdrop-filter: var(--blur);
  border: 1px solid var(--glass-border);
  border-radius: 20px;
  box-shadow:
    0 16px 48px rgba(46, 8, 84, 0.08),
    var(--glass-inner);
  position: relative;
  overflow: hidden;
}

.login-container::before {
  content: '';
  position: absolute;
  top: -50%;
  left: -50%;
  width: 200%;
  height: 200%;
  background: radial-gradient(circle at 30% 40%, rgba(126, 87, 194, 0.04), transparent 60%);
  pointer-events: none;
}

.login-header-decor {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 4px;
  background: var(--primary);
}

.login-icon-box {
  width: 68px;
  height: 68px;
  background: rgba(126, 87, 194, 0.1);
  border-radius: 18px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 0 auto 24px;
  border: 1px solid rgba(126, 87, 194, 0.1);
}

.login-icon-box svg {
  width: 34px;
  height: 34px;
  stroke: var(--primary);
  stroke-width: 1.5;
  fill: none;
}

.login-title {
  font-size: 26px;
  font-weight: 700;
  color: var(--dark);
  text-align: center;
  margin-bottom: 6px;
}

.login-subtitle {
  font-size: 14px;
  color: rgba(46, 8, 84, 0.6);
  text-align: center;
  margin-bottom: 32px;
}

.error-message {
  display: none;
  align-items: center;
  gap: 10px;
  padding: 14px 18px;
  background: rgba(236, 64, 122, 0.06);
  backdrop-filter: blur(8px);
  border: 1px solid rgba(236, 64, 122, 0.2);
  border-radius: 12px;
  margin-bottom: 20px;
}

.error-message.show {
  display: flex;
  animation: shakeX 0.4s ease;
}

.error-message svg {
  width: 20px;
  height: 20px;
  stroke: #ec407a;
  stroke-width: 1.5;
  fill: none;
  flex-shrink: 0;
}

.error-message span {
  font-size: 13px;
  color: #ec407a;
  font-weight: 500;
}

@keyframes shakeX {

  0%,
  100% {
    transform: translateX(0);
  }

  20%,
  60% {
    transform: translateX(-6px);
  }

  40%,
  80% {
    transform: translateX(6px);
  }
}

.form-group {
  margin-bottom: 20px;
}

.form-label {
  display: block;
  font-size: 13px;
  font-weight: 600;
  color: rgba(46, 8, 84, 0.8);
  margin-bottom: 8px;
}

.input-wrapper {
  position: relative;
  display: flex;
  align-items: center;
}

.input-icon-box {
  position: absolute;
  left: 12px;
  width: 36px;
  height: 36px;
  background: rgba(126, 87, 194, 0.08);
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  pointer-events: none;
  transition: all var(--transition);
}

.input-icon-box svg {
  width: 18px;
  height: 18px;
  stroke: var(--primary);
  stroke-width: 1.5;
  fill: none;
}

.form-input {
  width: 100%;
  padding: 14px 14px 14px 60px;
  background: rgba(255, 255, 255, 0.5);
  backdrop-filter: blur(10px);
  border: 1px solid var(--glass-border);
  border-radius: 12px;
  font-size: 14px;
  font-family: inherit;
  color: var(--dark);
  transition: all var(--transition);
  outline: none;
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.6);
}

.form-input::placeholder {
  color: rgba(46, 8, 84, 0.35);
}

.form-input:focus {
  border-color: var(--primary);
  box-shadow:
    0 0 0 4px var(--primary-light),
    inset 0 1px 0 rgba(255, 255, 255, 0.8);
  background: rgba(255, 255, 255, 0.7);
}

.form-input:focus~.input-icon-box {
  background: rgba(126, 87, 194, 0.15);
}

.password-toggle {
  position: absolute;
  right: 14px;
  background: none;
  border: none;
  cursor: pointer;
  padding: 4px;
  color: rgba(46, 8, 84, 0.4);
}

.password-toggle svg {
  width: 20px;
  height: 20px;
  stroke: currentColor;
  stroke-width: 1.5;
  fill: none;
  transition: color var(--transition);
}

.password-toggle:hover svg {
  color: rgba(46, 8, 84, 0.8);
}

.password-strength {
  margin-top: 10px;
  display: flex;
  gap: 6px;
  align-items: center;
}

.strength-bar {
  flex: 1;
  height: 4px;
  border-radius: 4px;
  background: rgba(46, 8, 84, 0.08);
  transition: background var(--transition);
}

.strength-bar--weak {
  background: #ec407a;
}

.strength-bar--medium {
  background: #ffa726;
}

.strength-bar--strong {
  background: #66bb6a;
}

.strength-text {
  font-size: 11px;
  font-weight: 600;
  min-width: 28px;
  text-align: right;
  color: rgba(46, 8, 84, 0.6);
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

.form-options {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin: 24px 0 28px;
}

.checkbox-wrapper {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
}

.custom-checkbox {
  width: 20px;
  height: 20px;
  border: 1.5px solid rgba(46, 8, 84, 0.2);
  border-radius: 6px;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all var(--transition);
  background: rgba(255, 255, 255, 0.4);
}

.checkbox-wrapper input {
  display: none;
}

.checkbox-wrapper input:checked+.custom-checkbox {
  background: var(--primary);
  border-color: var(--primary);
}

.checkbox-wrapper input:checked+.custom-checkbox svg {
  opacity: 1;
}

.custom-checkbox svg {
  width: 14px;
  height: 14px;
  stroke: #fff;
  stroke-width: 3;
  fill: none;
  opacity: 0;
}

.checkbox-label {
  font-size: 13px;
  color: rgba(46, 8, 84, 0.7);
}

.forgot-link {
  font-size: 13px;
  font-weight: 500;
  color: rgba(46, 8, 84, 0.5);
  text-decoration: none;
  padding: 4px 12px;
  border-radius: 6px;
  transition: all 0.25s ease;
  position: relative;
}

.forgot-link::after {
  content: '';
  position: absolute;
  bottom: 2px;
  left: 12px;
  right: 12px;
  height: 1.5px;
  background: var(--primary);
  transform: scaleX(0);
  transition: transform 0.25s ease;
  border-radius: 2px;
}

.forgot-link:hover {
  color: var(--primary);
  background: rgba(126, 87, 194, 0.06);
}

.forgot-link:hover::after {
  transform: scaleX(1);
}

.login-actions {
  display: flex;
  gap: 12px;
}

.login-button {
  flex: 1;
  padding: 16px;
  background: var(--primary);
  color: #fff;
  border: none;
  border-radius: 12px;
  font-size: 16px;
  font-weight: 600;
  cursor: pointer;
  transition: all var(--transition);
  font-family: inherit;
  box-shadow:
    0 8px 24px rgba(126, 87, 194, 0.3),
    inset 0 1px 0 rgba(255, 255, 255, 0.2);
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
}

.skip-button {
  flex-shrink: 0;
  padding: 16px 22px;
  background: rgba(255, 255, 255, 0.6);
  color: var(--primary);
  border: 1px solid rgba(126, 87, 194, 0.25);
  border-radius: 12px;
  font-size: 15px;
  font-weight: 600;
  cursor: pointer;
  transition: all var(--transition);
  font-family: inherit;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
}

.skip-button svg {
  width: 18px;
  height: 18px;
  stroke: currentColor;
  stroke-width: 1.8;
  fill: none;
}

.skip-button:hover {
  background: rgba(126, 87, 194, 0.08);
  border-color: var(--primary);
  transform: translateY(-2px);
}

.skip-button:active {
  transform: translateY(0);
}

.login-button:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow:
    0 12px 32px rgba(126, 87, 194, 0.4),
    inset 0 1px 0 rgba(255, 255, 255, 0.2);
}

.login-button:active {
  transform: translateY(0);
}

.login-button:disabled {
  opacity: 0.85;
  cursor: not-allowed;
}

.login-button__spinner {
  width: 16px;
  height: 16px;
  border: 2px solid rgba(255, 255, 255, 0.35);
  border-top-color: #fff;
  border-radius: 50%;
  animation: spin 0.7s linear infinite;
}

.anti-brute {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  margin-top: 18px;
  font-size: 11px;
  color: rgba(46, 8, 84, 0.4);
}

.anti-brute svg {
  width: 16px;
  height: 16px;
  stroke: currentColor;
  stroke-width: 1.5;
  fill: none;
}

.page-footer {
  position: absolute;
  bottom: 24px;
  left: 0;
  width: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
}

.footer-badges {
  display: flex;
  gap: 14px;
  align-items: center;
}

.badge-item {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 4px 14px;
  background: var(--glass-bg);
  backdrop-filter: blur(12px);
  border: 1px solid var(--glass-border);
  border-radius: 20px;
  font-size: 10px;
  font-weight: 600;
  color: rgba(46, 8, 84, 0.6);
  box-shadow: var(--glass-inner);
}

.badge-item svg {
  width: 14px;
  height: 14px;
  stroke: var(--primary);
  stroke-width: 1.5;
  fill: none;
}

.footer-copyright {
  font-size: 11px;
  color: rgba(46, 8, 84, 0.3);
}

@media (max-width: 768px) {
  .login-container {
    padding: 32px 24px;
  }

  .back-button {
    left: 16px;
    top: 16px;
    padding: 8px 14px;
    font-size: 12px;
  }
}

@media (max-width: 480px) {
  .back-button {
    padding: 10px 16px;
  }

  .login-actions {
    flex-direction: column;
  }
}
</style>
