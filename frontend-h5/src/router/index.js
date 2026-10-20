import { createRouter, createWebHistory } from 'vue-router'
import { getToken } from '@/utils/auth'

const routes = [
  {
    path: '/volunteer/apply',
    name: 'VolunteerApply',
    component: () => import('@/views/volunteer/apply.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/volunteer/work',
    name: 'VolunteerWork',
    component: () => import('@/views/volunteer/work.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/volunteer',
    name: 'Volunteer',
    component: () => import('@/views/volunteer/index.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/',
    name: 'Home',
    component: () => import('@/views/home/index.vue')
  },
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/index.vue')
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/register/index.vue')
  },
  {
    path: '/forget-password',
    name: 'ForgetPassword',
    component: () => import('@/views/forget-password/index.vue')
  },
  {
    path: '/animals',
    name: 'AnimalList',
    component: () => import('@/views/animal/list.vue')
  },
  {
    path: '/animals/:id',
    name: 'AnimalDetail',
    component: () => import('@/views/animal/detail.vue')
  },
  {
    path: '/news',
    name: 'NewsList',
    component: () => import('@/views/news/list.vue')
  },
  {
    path: '/news/:id',
    name: 'NewsDetail',
    component: () => import('@/views/news/detail.vue')
  },
  {
    path: '/adoption/apply/:animalId',
    name: 'AdoptionApply',
    component: () => import('@/views/adoption/apply.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/adoption/:id',
    name: 'AdoptionDetail',
    component: () => import('@/views/adoption/detail.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/rescue/report',
    name: 'RescueReport',
    component: () => import('@/views/rescue/report.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/rescue/:id',
    name: 'RescueDetail',
    component: () => import('@/views/rescue/detail.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/favorites',
    name: 'Favorites',
    component: () => import('@/views/favorite/index.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/messages',
    name: 'MessageList',
    component: () => import('@/views/message/index.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/messages/:id',
    name: 'MessageDetail',
    component: () => import('@/views/message/detail.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/settings',
    name: 'Settings',
    component: () => import('@/views/settings/index.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/about',
    name: 'About',
    component: () => import('@/views/about/index.vue')
  },
  {
    path: '/agreement',
    name: 'Agreement',
    component: () => import('@/views/agreement/index.vue')
  },
  {
    path: '/profile',
    name: 'Profile',
    component: () => import('@/views/profile/index.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/profile/adoptions',
    name: 'ProfileAdoptions',
    component: () => import('@/views/profile/adoptions.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/profile/rescues',
    name: 'ProfileRescues',
    component: () => import('@/views/profile/rescues.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/profile/edit',
    name: 'ProfileEdit',
    component: () => import('@/views/profile/edit.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/profile/password',
    name: 'ProfilePassword',
    component: () => import('@/views/profile/password.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('@/views/not-found.vue')
  }
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
  scrollBehavior() {
    return { top: 0 }
  }
})

router.beforeEach((to, from, next) => {
  const token = getToken()
  if (to.meta.requiresAuth && !token) {
    next({ name: 'Login', query: { redirect: to.fullPath } })
  } else if ((to.path === '/login' || to.path === '/register' || to.path === '/forget-password') && token) {
    next({ name: 'Home' })
  } else {
    next()
  }
})

export default router