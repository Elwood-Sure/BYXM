import { createApp } from 'vue'
import { createPinia } from 'pinia'
import router from './router'
import App from './App.vue'
import { redirectIfAdmin } from '@/utils/adminRedirect'
import { mountPortalToken } from '@/utils/portal-entry'
import { preloadAMap, addAMapPreconnect } from '@/utils/amap'

// Vant 样式
import 'vant/lib/index.css'
// 全局样式
import './assets/styles/main.css'

// 门户跳入：若 URL 携带登录 token，先落地本地存储再进入应用
mountPortalToken()
addAMapPreconnect()
preloadAMap()

redirectIfAdmin()

const app = createApp(App)
app.use(createPinia())
app.use(router)
app.mount('#app')