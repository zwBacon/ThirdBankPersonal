<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import WelcomePage from '@/views/auth/WelcomePage.vue'
import LoginPage from '@/views/auth/LoginPage.vue'
import MessageContainer from '@/components/MessageContainer.vue'
import ConfirmDialog from '@/components/ConfirmDialog.vue'
import { useUserStore } from '@/stores/user'
import { authApi } from '@/api/auth'

const router = useRouter()
const userStore = useUserStore()

/** 已登录则直接进入业务界面；未登录展示欢迎 + 登录 */
const showWelcome = ref(!userStore.token)
const showLogin = ref(false)
const showSkeleton = ref(false)
const isTransitioning = ref(false)
const ready = ref(!userStore.token)

onMounted(async () => {
  if (!userStore.token) return
  try {
    if (!userStore.userInfo) {
      const data = await authApi.me()
      userStore.applyLogin(data)
    }
    ready.value = true
  } catch {
    userStore.clearToken()
    showWelcome.value = true
    ready.value = true
  }
})

function handleNavigateLogin() {
  if (isTransitioning.value) return
  isTransitioning.value = true
  showWelcome.value = false
}

function onWelcomeLeaveDone() {
  showSkeleton.value = true
  setTimeout(() => {
    showSkeleton.value = false
    showLogin.value = true
    isTransitioning.value = false
  }, 400)
}

function handleNavigateWelcome() {
  if (isTransitioning.value) return
  isTransitioning.value = true
  showLogin.value = false
}

function onLoginLeaveDone() {
  showSkeleton.value = true
  setTimeout(() => {
    showSkeleton.value = false
    showWelcome.value = true
    isTransitioning.value = false
  }, 400)
}

function handleLoginSuccess() {
  if (isTransitioning.value) return
  isTransitioning.value = true
  showLogin.value = false
  ready.value = true
  router.push({ name: 'dashboard' }).catch(() => {
    /* 路由守卫会兜底处理登录态 */
  })
}

function onLoginLeaveToDashboard() {
  showSkeleton.value = true
  setTimeout(() => {
    showSkeleton.value = false
    isTransitioning.value = false
  }, 400)
}

function handleLoginAfterLeave() {
  if (showWelcome.value) {
    onLoginLeaveDone()
  } else {
    onLoginLeaveToDashboard()
  }
}
</script>

<template>
  <div class="app-shell">
    <div class="glow-orbs">
      <div class="glow-orb"></div>
      <div class="glow-orb"></div>
      <div class="glow-orb"></div>
    </div>

    <Transition name="welcome" @after-leave="onWelcomeLeaveDone">
      <WelcomePage v-if="showWelcome" @navigate-login="handleNavigateLogin" />
    </Transition>

    <Transition name="skeleton">
      <div v-if="showSkeleton" class="skeleton-loader" aria-hidden="true" aria-busy="true">
        <div class="skeleton-bar"></div>
        <div class="skeleton-bar"></div>
        <div class="skeleton-bar"></div>
      </div>
    </Transition>

    <Transition name="login" @after-leave="handleLoginAfterLeave">
      <LoginPage v-if="showLogin" @navigate-welcome="handleNavigateWelcome" @login-success="handleLoginSuccess" />
    </Transition>

    <router-view v-if="ready && !showWelcome && !showLogin && !showSkeleton" />

    <MessageContainer />
    <ConfirmDialog />
  </div>
</template>

<style scoped>
@import '@/assets/styles/variables.css';

.app-shell {
  position: fixed;
  inset: 0;
  overflow-y: auto;
  background: linear-gradient(135deg, #e9e1f5 0%, #ded5ee 50%, #eee7f8 100%);
  background-attachment: fixed;
}

.glow-orbs {
  position: fixed;
  inset: 0;
  z-index: 0;
  pointer-events: none;
  overflow: hidden;
}

.glow-orb {
  position: absolute;
  border-radius: 50%;
  filter: blur(90px);
  opacity: 0.6;
  animation: floatOrb 15s ease-in-out infinite alternate;
}

.glow-orb:nth-child(1) {
  width: 600px;
  height: 600px;
  background: rgba(230, 200, 240, 0.6);
  top: -15%;
  left: -10%;
  animation-duration: 18s;
}

.glow-orb:nth-child(2) {
  width: 500px;
  height: 500px;
  background: rgba(200, 210, 245, 0.5);
  bottom: -10%;
  right: -5%;
  animation-duration: 22s;
  animation-delay: -5s;
}

.glow-orb:nth-child(3) {
  width: 450px;
  height: 450px;
  background: rgba(245, 225, 245, 0.7);
  top: 40%;
  left: 50%;
  animation-duration: 25s;
  animation-delay: -10s;
  opacity: 0.5;
}

@keyframes floatOrb {
  0% {
    transform: translate(0, 0) scale(1);
  }

  100% {
    transform: translate(80px, -60px) scale(1.15);
  }
}

.skeleton-loader {
  position: fixed;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 16px;
  z-index: 5;
  background: rgba(248, 249, 252, 0.8);
  backdrop-filter: blur(20px);
}

.skeleton-bar {
  height: 10px;
  border-radius: 8px;
  background: linear-gradient(90deg,
      rgba(126, 87, 194, 0.1) 25%,
      rgba(126, 87, 194, 0.25) 50%,
      rgba(126, 87, 194, 0.1) 75%);
  background-size: 200% 100%;
  animation: pulseSkel 1.6s ease-in-out infinite;
}

.skeleton-bar:nth-child(1) {
  width: 300px;
}

.skeleton-bar:nth-child(2) {
  width: 220px;
  animation-delay: 0.2s;
}

.skeleton-bar:nth-child(3) {
  width: 260px;
  animation-delay: 0.4s;
}

@keyframes pulseSkel {
  0% {
    background-position: 200% 0;
  }

  100% {
    background-position: -200% 0;
  }
}

.skeleton-enter-active,
.skeleton-leave-active {
  transition: opacity 300ms ease;
}

.skeleton-enter-from,
.skeleton-leave-to {
  opacity: 0;
}

.welcome-leave-active {
  transition:
    opacity 400ms ease,
    transform 400ms ease;
}

.welcome-leave-from {
  opacity: 1;
  transform: translateY(0) scale(1);
}

.welcome-leave-to {
  opacity: 0;
  transform: translateY(-24px) scale(0.98);
}

.login-enter-active {
  transition:
    transform 500ms cubic-bezier(0.23, 1, 0.32, 1),
    opacity 400ms ease;
}

.login-enter-from {
  opacity: 0;
  transform: translateY(100%);
}

.login-enter-to {
  opacity: 1;
  transform: translateY(0);
}

.login-leave-active {
  transition:
    transform 400ms cubic-bezier(0.23, 1, 0.32, 1),
    opacity 300ms ease;
}

.login-leave-from {
  opacity: 1;
  transform: translateY(0);
}

.login-leave-to {
  opacity: 0;
  transform: translateY(100%);
}
</style>
