import { createApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
import router from '@/common/router'
import { permission } from '@/common/directives/permission'
import '@/common/styles/index.css'

const app = createApp(App)

// pinia 必须先于 router 安装：路由守卫依赖登录会话状态
app.use(createPinia())
app.use(router)
app.directive('permission', permission)

app.mount('#app')
