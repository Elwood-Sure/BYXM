import { createRouter, createWebHistory } from 'vue-router'
import { getToken } from '@/utils/auth'
import { useUserStore } from '@/stores/user'

const routes = [
  {
    path: '/login',
    name: 'AdminLogin',
    component: () => import('@/views/login/index.vue')
  },
  {
    path: '/admin',
    component: () => import('@/layouts/AdminLayout.vue'),
    meta: { requiresAuth: true, requiresAdmin: true },
    children: [
      {
        path: '',
        redirect: '/admin/dashboard'
      },
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/admin/dashboard/index.vue')
      },
      {
        path: 'animals',
        name: 'AnimalsManage',
        component: () => import('@/views/admin/animals/index.vue')
      },
      {
        path: 'volunteers',
        name: 'VolunteersManage',
        component: () => import('@/views/admin/volunteers/index.vue')
      },
      {
        path: 'adoptions',
        name: 'AdoptionsManage',
        component: () => import('@/views/admin/adoptions/index.vue')
      },
      {
        path: 'rescues',
        name: 'RescuesManage',
        component: () => import('@/views/admin/rescues/index.vue')
      },
      {
        path: 'users',
        name: 'UsersManage',
        component: () => import('@/views/admin/users/index.vue')
      },
      {
        path: 'logs',
        name: 'LogsManage',
        component: () => import('@/views/admin/logs/index.vue')
      },
      {
        path: 'login-logs',
        name: 'LoginLogsManage',
        component: () => import('@/views/admin/login-log/index.vue')
      },
      {
        path: 'news',
        name: 'NewsManage',
        component: () => import('@/views/admin/news/index.vue')
      },
      {
        path: 'banner',
        name: 'BannerManage',
        component: () => import('@/views/admin/banner/index.vue')
      },
      {
        path: 'animal-health',
        name: 'AnimalHealthManage',
        component: () => import('@/views/admin/animal-health/index.vue')
      },
      {
        path: 'messages',
        name: 'MessagesManage',
        component: () => import('@/views/admin/messages/index.vue')
      },
      {
        path: 'settings',
        name: 'SettingsManage',
        component: () => import('@/views/admin/settings/index.vue')
      },
      {
        path: 'profile',
        name: 'AdminProfile',
        component: () => import('@/views/admin/profile/index.vue')
      }
    ]
  },
  {
    path: '/',
    redirect: '/admin/dashboard'
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'AdminNotFound',
    component: () => import('@/views/not-found.vue')
  }
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes
})

router.beforeEach(async (to, from, next) => {
  const userStore = useUserStore()
  const token = getToken()

  if (to.meta.requiresAuth && !token) {
    next({ name: 'AdminLogin', query: { redirect: to.fullPath } })
    return
  }

  if (to.path === '/login' && token) {
    next({ name: 'Dashboard' })
    return
  }

  // FE-6：权限判定基于服务端用户信息（store 单一数据源），localStorage 角色不再作为依据
  if (to.meta.requiresAdmin) {
    try {
      if (!userStore.userInfo) {
        await userStore.fetchUserInfo()
      }
      if (!userStore.isAdmin) {
        userStore.logout()
        next({ name: 'AdminLogin' })
        return
      }
    } catch (e) {
      // token 失效或服务端不可达时回到登录页
      userStore.logout()
      next({ name: 'AdminLogin' })
      return
    }
  }

  next()
})

export default router