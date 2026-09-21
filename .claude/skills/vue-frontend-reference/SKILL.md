---
name: vue-frontend-reference
description: Vue 3 前端开发参考手册（三端通用）。覆盖 create-vue 脚手架初始化、Axios 实例封装/请求拦截器 token 注入/响应拦截器 401 处理、Vue Router 4 导航守卫 beforeEach/路由懒加载、Pinia 状态管理（Option Store & Setup Store）、unplugin-vue-components 组件自动按需导入。Make sure to use this skill whenever the user initializes a Vue 3 project, configures Axios, sets up router guards, writes Pinia stores, configures component auto-import, or works on any frontend-* directory. Also trigger on mentions of Vue 3, Vite, Vue Router, Pinia, Axios, Element Plus, Vant UI, or component registration.
---

# Vue 3 前端开发参考手册（三端通用）

基于 CLAUDE.md 前端技术栈（Vue 3 + Vite + Pinia + Vue Router 4 + Axios + Element Plus / Vant UI），整合以下 5 个官方仓库的核心知识。

---

## 一、仓库与用途

| 仓库 | 用途 | 本项目匹配点 |
|------|------|-------------|
| [vuejs/create-vue](https://github.com/vuejs/create-vue) | Vue 3 官方脚手架 | 三端 Vite + Pinia + Vue Router 4 工程初始化模板，`.env` 环境变量配置 |
| [axios/axios](https://github.com/axios/axios) | Axios HTTP 客户端 | 请求拦截器自动注入 `Authorization: Bearer <token>`、响应拦截器统一错误提示与 401 跳转登录 |
| [unplugin/unplugin-vue-components](https://github.com/unplugin/unplugin-vue-components) | Vue 组件自动按需导入 | H5 端 Vant UI 按需引入、PC 端 Element Plus 按需引入，减少打包体积 |
| [vuejs/pinia](https://github.com/vuejs/pinia) | Pinia 状态管理 | 用户状态（token/角色/个人信息）、动物列表缓存、管理员数据刷新标记 |
| [vuejs/router](https://github.com/vuejs/router) | Vue Router 4 | `beforeEach` 导航守卫（token 判断 + 未登录跳转）、路由懒加载、管理端权限守卫 |

---

## 二、关键代码模式

### 2.1 工程初始化（create-vue 模板）

```bash
# H5 移动端
npm create vue@latest frontend-h5 -- --router --pinia --vitest=false

# PC 用户端
npm create vue@latest frontend-pc -- --router --pinia --vitest=false

# PC 管理后台
npm create vue@latest frontend-admin -- --router --pinia --vitest=false
```

### 2.2 Axios 实例封装

```javascript
// @/api/request.js
import axios from 'axios'
import { getToken, removeToken } from '@/utils/auth'
import { showToast } from '@/utils/toast'

const request = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,  // 从 .env 读取，禁止硬编码
  timeout: 15000,
})

// 请求拦截器：自动注入 JWT token
request.interceptors.request.use(
  config => {
    const token = getToken()
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  error => Promise.reject(error)
)

// 响应拦截器：统一错误处理 + 401 自动跳转登录
request.interceptors.response.use(
  response => {
    const { data } = response
    if (data.code !== 200) {
      showToast(data.message || '请求失败')
      return Promise.reject(new Error(data.message))
    }
    return data  // 解包，组件直接拿到 { code, message, data }
  },
  error => {
    if (error.response?.status === 401) {
      removeToken()
      showToast('登录已过期，请重新登录')
      router.push('/login')
    }
    return Promise.reject(error)
  }
)

export default request
```

### 2.3 环境变量

```bash
# .env.development
VITE_API_BASE_URL=http://localhost:8080

# .env.production
VITE_API_BASE_URL=https://api.example.com
```

### 2.4 Token 管理工具

```javascript
// @/utils/auth.js
const TOKEN_KEY = 'stray_animal_token'

export function getToken() {
  return localStorage.getItem(TOKEN_KEY)
}

export function setToken(token) {
  localStorage.setItem(TOKEN_KEY, token)
}

export function removeToken() {
  localStorage.removeItem(TOKEN_KEY)
}
```

### 2.5 Vue Router 导航守卫

```javascript
// @/router/index.js
import { createRouter, createWebHistory } from 'vue-router'
import { getToken } from '@/utils/auth'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    // 无需登录
    { path: '/', name: 'Home', component: () => import('@/views/home/index.vue') },
    { path: '/animals', name: 'AnimalList', component: () => import('@/views/animal/list.vue') },
    { path: '/animals/:id', name: 'AnimalDetail', component: () => import('@/views/animal/detail.vue') },
    { path: '/login', name: 'Login', component: () => import('@/views/login/index.vue') },
    { path: '/register', name: 'Register', component: () => import('@/views/register/index.vue') },
    // 需要登录
    { path: '/adoption/apply/:animalId', name: 'AdoptionApply', meta: { requiresAuth: true } },
    { path: '/profile', name: 'Profile', meta: { requiresAuth: true } },
    { path: '/rescue/report', name: 'RescueReport', meta: { requiresAuth: true } },
  ],
})

router.beforeEach((to, from, next) => {
  if (to.meta.requiresAuth && !getToken()) {
    next({ path: '/login', query: { redirect: to.fullPath } })
  } else {
    next()
  }
})

export default router
```

### 2.6 路由懒加载（管理端按模块分组）

```javascript
// 管理端路由配置
{
  path: '/admin',
  meta: { requiresAuth: true, requiresRole: 'ADMIN' },
  children: [
    // 动物管理
    {
      path: 'animals',
      name: 'AdminAnimals',
      component: () => import('@/views/admin/animals/index.vue'),
    },
    // 领养审核
    {
      path: 'adoptions',
      name: 'AdminAdoptions',
      component: () => import('@/views/admin/adoptions/index.vue'),
    },
    // 救助管理
    {
      path: 'rescues',
      name: 'AdminRescues',
      component: () => import('@/views/admin/rescues/index.vue'),
    },
    // 用户管理
    {
      path: 'users',
      name: 'AdminUsers',
      component: () => import('@/views/admin/users/index.vue'),
    },
    // 操作日志
    {
      path: 'logs',
      name: 'AdminLogs',
      component: () => import('@/views/admin/logs/index.vue'),
    },
    // 数据看板
    {
      path: 'dashboard',
      name: 'AdminDashboard',
      component: () => import('@/views/admin/dashboard/index.vue'),
    },
  ],
}
```

### 2.7 Pinia 用户状态管理

```javascript
// @/stores/user.js — Option Store 风格
import { defineStore } from 'pinia'
import { getToken, setToken, removeToken } from '@/utils/auth'
import { loginApi, getUserInfoApi } from '@/api/user'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: getToken() || '',
    userInfo: null,  // { id, username, phone, email, avatarUrl, role }
  }),

  getters: {
    isLoggedIn: (state) => !!state.token,
    role: (state) => state.userInfo?.role || 'GUEST',
  },

  actions: {
    async login({ username, password }) {
      const res = await loginApi({ username, password })
      this.token = res.data.token
      setToken(this.token)
      await this.fetchUserInfo()
    },

    async fetchUserInfo() {
      const res = await getUserInfoApi()
      this.userInfo = res.data
    },

    logout() {
      this.token = ''
      this.userInfo = null
      removeToken()
    },
  },
})
```

```javascript
// @/stores/animal.js — Setup Store 风格
import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { getAnimalListApi } from '@/api/animal'

export const useAnimalStore = defineStore('animal', () => {
  const list = ref([])
  const total = ref(0)
  const loading = ref(false)

  const adoptedCount = computed(() => list.value.filter(a => a.status === '已领养').length)

  async function fetchList(params) {
    loading.value = true
    try {
      const res = await getAnimalListApi(params)
      list.value = res.data.records
      total.value = res.data.total
    } finally {
      loading.value = false
    }
  }

  return { list, total, loading, adoptedCount, fetchList }
})
```

### 2.8 API 接口按模块拆分

```javascript
// @/api/user.js
import request from './request'

export function loginApi(data)     { return request.post('/api/auth/login', data) }
export function registerApi(data)  { return request.post('/api/auth/register', data) }
export function getUserInfoApi()   { return request.get('/api/user/profile') }
export function updateUserApi(data) { return request.put('/api/user/profile', data) }

// @/api/animal.js
import request from './request'

export function getAnimalListApi(params)   { return request.get('/api/animals', { params }) }
export function getAnimalDetailApi(id)      { return request.get(`/api/animals/${id}`) }
export function createAnimalApi(data)       { return request.post('/api/admin/animals', data) }
export function updateAnimalApi(id, data)   { return request.put(`/api/admin/animals/${id}`, data) }
export function deleteAnimalApi(id)          { return request.delete(`/api/admin/animals/${id}`) }

// @/api/adoption.js
import request from './request'

export function applyAdoptionApi(data)       { return request.post('/api/adoption/apply', data) }
export function getMyApplicationsApi(params) { return request.get('/api/adoption/my', { params }) }
export function reviewAdoptionApi(id, data)  { return request.post(`/api/admin/adoption/${id}/review`, data) }

// @/api/rescue.js
import request from './request'

export function reportRescueApi(data)        { return request.post('/api/rescue/report', data) }
export function getRescueListApi(params)     { return request.get('/api/admin/rescues', { params }) }
export function handleRescueApi(id, data)    { return request.put(`/api/admin/rescues/${id}/handle`, data) }
```

### 2.9 unplugin-vue-components 按需导入配置

```javascript
// vite.config.js — H5 端（Vant UI 按需引入）
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import Components from 'unplugin-vue-components/vite'
import { VantResolver } from 'unplugin-vue-components/resolvers'

export default defineConfig({
  plugins: [
    vue(),
    Components({
      resolvers: [VantResolver()],  // 自动按需导入 Vant 组件
    }),
  ],
})
```

```javascript
// vite.config.js — PC 端（Element Plus 按需引入）
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import Components from 'unplugin-vue-components/vite'
import { ElementPlusResolver } from 'unplugin-vue-components/resolvers'

export default defineConfig({
  plugins: [
    vue(),
    Components({
      resolvers: [ElementPlusResolver()],  // 自动按需导入 Element Plus 组件
    }),
  ],
})
```

### 2.10 错误状态覆盖模式（四态组件模板）

```vue
<template>
  <div class="page">
    <!-- 加载态：骨架屏/Spin -->
    <van-loading v-if="loading" size="24" vertical>加载中...</van-loading>

    <!-- 错误态：提示 + 重试按钮 -->
    <van-empty v-else-if="error" image="error" description="加载失败，请重试">
      <van-button type="primary" @click="fetchData">重新加载</van-button>
    </van-empty>

    <!-- 空态：提示 + 引导操作 -->
    <van-empty v-else-if="isEmpty" image="search" description="暂无数据" />

    <!-- 正常渲染 -->
    <div v-else class="content">
      <!-- 实际内容 -->
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'

const loading = ref(true)
const error = ref(false)
const dataList = ref([])

const isEmpty = computed(() => !loading.value && !error.value && dataList.value.length === 0)

async function fetchData() {
  loading.value = true
  error.value = false
  try {
    const res = await getAnimalListApi({ page: 1, size: 10 })
    dataList.value = res.data.records
  } catch (e) {
    error.value = true
  } finally {
    loading.value = false
  }
}
</script>
```

---

## 三、使用时机

| 开发场景 | 参考章节 |
|---------|---------|
| 初始化前端工程 | 2.1 工程初始化 |
| 封装 Axios 实例 | 2.2 Axios 实例封装 |
| 配置环境变量 | 2.3 环境变量 |
| Token 存取 | 2.4 Token 管理工具 |
| 路由配置 + 守卫 | 2.5 导航守卫 & 2.6 路由懒加载 |
| 状态管理 | 2.7 Pinia Store |
| 接口按模块拆分 | 2.8 API 接口定义 |
| 组件按需导入 | 2.9 unplugin-vue-components |
| 页面四态覆盖 | 2.10 错误状态覆盖模式 |