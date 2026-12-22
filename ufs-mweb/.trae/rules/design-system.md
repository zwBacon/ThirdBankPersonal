---
alwaysApply: false
---

# 设计系统：明亮极光毛玻璃 (Light Aurora Glassmorphism)

## 核心视觉原则

- 明亮底色：主背景为极浅灰白 #F8F9FC，禁用纯黑或深色背景
- 真实玻璃质感：所有卡片/输入框使用 rgba(255,255,255,0.55) + backdrop-filter: blur(20px)
- 灵魂高光：玻璃卡片必须带有顶部内发光 box-shadow: inset 0 1px 0 rgba(255,255,255,0.9)
- 极光光晕：背景需包含 3 个巨大的、缓慢浮动的柔和浅紫/浅蓝模糊色块

## 颜色规范

- 主强调色：#7E57C2 (明亮紫)
- 辅助深色：#2E0854 (用于文字，确保高对比度)
- 玻璃背景：rgba(255, 255, 255, 0.55)
- 玻璃边框：rgba(255, 255, 255, 0.8)
- 错误色：#EC407A
- 成功色：#66BB6A

## 交互与动画

- 页面切换：欢迎页淡出上移，登录页从底部滑入，中间穿插骨架屏
- 输入框聚焦：边框变紫，左侧图标背景加深，带有紫色外发光
- 按钮悬停：translateY(-3px) scale(1.02)，带有紫色扩散阴影
- 缓动函数：cubic-bezier(0.23, 1, 0.32, 1)

## 技术栈

- Vue 3 (<script setup lang="ts">)
- 样式使用 <style scoped>，全局变量引用 variables.css
- 动画优先使用 CSS transitions，页面级切换使用 Vue <Transition>
