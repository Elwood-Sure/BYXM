import { createApp } from 'vue'
import { createPinia } from 'pinia'
import router from './router'
import App from './App.vue'
import { redirectIfAdmin } from '@/utils/adminRedirect'
import { mountPortalToken } from '@/utils/portal-entry'
import { preloadAMap, addAMapPreconnect } from '@/utils/amap'

import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import './assets/styles/main.css'

// 门户跳入：若 URL 携带登录 token，先落地本地存储再进入应用
mountPortalToken()
addAMapPreconnect()
preloadAMap()

redirectIfAdmin()

const app = createApp(App)
app.use(ElementPlus)
app.use(createPinia())
app.use(router)
app.mount('#app')