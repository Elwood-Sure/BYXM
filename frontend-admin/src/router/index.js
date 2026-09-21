import { createRouter, createWebHistory } from 'vue-router'
import { getToken } from '@/utils/auth'

const routes = [
  {
    path: '/login',
    name: 'AdminLogin',
    component: () => import('@/views/login/index.vue')
  },
  {
    path: '/admin',
    component: () => import('@/App.vue'),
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
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  const token = getToken()

  if (to.meta.requiresAuth && !token) {
    next({ name: 'AdminLogin', query: { redirect: to.fullPath } })
    return
  }

  if (to.path === '/login' && token) {
    next({ name: 'Dashboard' })
    return
  }

  if (to.meta.requiresAdmin) {
    const userRole = localStorage.getItem('stray_animal_admin_role')
    if (userRole !== 'ADMIN' && userRole !== 'SUPER_ADMIN') {
      next({ name: 'AdminLogin' })
      return
    }
  }

  next()
})

export default router