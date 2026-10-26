<template>
  <el-container class="admin-layout">
    <!-- 桌面端侧边栏 -->
    <el-aside v-if="!isMobile" :width="isCollapse ? '64px' : '220px'" class="admin-sidebar">
      <div class="sidebar-header">
        <span v-if="!isCollapse" class="sidebar-title">救助平台管理</span>
        <span v-else class="sidebar-title-short">平台</span>
      </div>
      <el-menu
        :default-active="activeMenu"
        :collapse="isCollapse"
        :collapse-transition="false"
        router
        background-color="#304156"
        text-color="#bfcbd9"
        active-text-color="#409EFF"
      >
        <template v-for="item in menuItems" :key="item.index">
          <el-sub-menu v-if="item.children && item.children.length" :index="item.index">
            <template #title>
              <el-icon><component :is="item.icon" /></el-icon>
              <span>{{ item.title }}</span>
            </template>
            <el-menu-item v-for="child in item.children" :key="child.index" :index="child.index">
              <el-icon><component :is="child.icon" /></el-icon>
              <span>{{ child.title }}</span>
            </el-menu-item>
          </el-sub-menu>
          <el-menu-item v-else :index="item.index">
            <el-icon><component :is="item.icon" /></el-icon>
            <span>{{ item.title }}</span>
          </el-menu-item>
        </template>
      </el-menu>
    </el-aside>

    <!-- 移动端抽屉菜单 -->
    <el-drawer v-model="drawerVisible" direction="ltr" :with-header="false" size="220px" class="mobile-drawer">
      <div class="sidebar-header">
        <span class="sidebar-title">救助平台管理</span>
      </div>
      <el-menu
        :default-active="activeMenu"
        router
        background-color="#304156"
        text-color="#bfcbd9"
        active-text-color="#409EFF"
        @select="drawerVisible = false"
      >
        <template v-for="item in menuItems" :key="item.index">
          <el-sub-menu v-if="item.children && item.children.length" :index="item.index">
            <template #title>
              <el-icon><component :is="item.icon" /></el-icon>
              <span>{{ item.title }}</span>
            </template>
            <el-menu-item v-for="child in item.children" :key="child.index" :index="child.index">
              <el-icon><component :is="child.icon" /></el-icon>
              <span>{{ child.title }}</span>
            </el-menu-item>
          </el-sub-menu>
          <el-menu-item v-else :index="item.index">
            <el-icon><component :is="item.icon" /></el-icon>
            <span>{{ item.title }}</span>
          </el-menu-item>
        </template>
      </el-menu>
    </el-drawer>

    <!-- 主区域 -->
    <el-container>
      <!-- 顶部栏 -->
      <el-header class="admin-header">
        <div class="header-left">
          <el-icon v-if="isMobile" class="collapse-btn" @click="drawerVisible = true" style="cursor:pointer;font-size:22px">
            <Fold />
          </el-icon>
          <el-icon v-else class="collapse-btn" @click="isCollapse = !isCollapse" style="cursor:pointer;font-size:20px">
            <Fold v-if="!isCollapse" />
            <Expand v-else />
          </el-icon>
          <span class="header-title">{{ currentTitle }}</span>
        </div>
        <div class="header-right">
          <el-button text type="primary" @click="goPortal" class="back-portal">返回门户</el-button>
          <el-badge :value="unreadCount" :hidden="!unreadCount" :max="99" class="admin-msg-badge">
            <el-icon style="cursor:pointer;font-size:18px" @click="goMessages"><Bell /></el-icon>
          </el-badge>
          <el-dropdown trigger="click" @command="handleCommand">
            <span class="user-info">
              <el-icon><UserFilled /></el-icon>
              {{ userStore.username || '管理员' }}
              <el-icon class="el-icon--right"><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                <el-dropdown-item command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <!-- 主内容区 -->
      <el-main class="admin-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessageBox, ElMessage } from 'element-plus'
import { DataAnalysis, Goods, Document, Van, User, Timer, Key, Reading, Picture, Setting, Fold, Expand, UserFilled, ArrowDown, Bell, Message, FirstAidKit } from '@element-plus/icons-vue'
import request from '@/api/request'
import { ElNotification } from 'element-plus'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const isCollapse = ref(false)
const drawerVisible = ref(false)
const unreadCount = ref(0)
let pollTimer = null
let lastUnread = 0

function goPortal() {
  window.location.href = '/portal/'
}

function goMessages() {
  router.push('/admin/messages')
}

async function pollUnread() {
  try {
    const res = await request.get('/api/messages/unread-count')
    const n = typeof res.data === 'number' ? res.data : (res.data?.count || 0)
    unreadCount.value = n
    if (n > lastUnread && lastUnread !== 0) {
      ElNotification({ title: '新消息', message: `您有 ${n - lastUnread} 条未读消息`, type: 'info' })
    }
    lastUnread = n
  } catch (e) {}
}

// 移动端断点判断
const isMobile = ref(false)
function checkMobile() {
  isMobile.value = window.matchMedia('(max-width: 768px)').matches
}
onMounted(() => {
  checkMobile()
  pollUnread()
  pollTimer = setInterval(pollUnread, 30000)
  window.addEventListener('resize', checkMobile)
})
onBeforeUnmount(() => {
  window.removeEventListener('resize', checkMobile)
  if (pollTimer) clearInterval(pollTimer)
})

// 完整菜单配置
const allMenus = [
  { index: '/admin/dashboard', title: '数据看板', icon: DataAnalysis, roles: ['SUPER_ADMIN', 'ADMIN'] },
  { index: '/admin/animals', title: '动物管理', icon: Goods, roles: ['SUPER_ADMIN', 'ADMIN'] },
  { index: '/admin/animal-health', title: '健康与检疫', icon: FirstAidKit, roles: ['SUPER_ADMIN', 'ADMIN'] },
  { index: '/admin/adoptions', title: '领养审核', icon: Document, roles: ['SUPER_ADMIN', 'ADMIN'] },
  { index: '/admin/volunteers', title: '志愿者管理', icon: UserFilled, roles: ['SUPER_ADMIN', 'ADMIN'] },
  { index: '/admin/rescues', title: '救助管理', icon: Van, roles: ['SUPER_ADMIN', 'ADMIN'] },
  { index: '/admin/users', title: '用户管理', icon: User, roles: ['SUPER_ADMIN', 'ADMIN'] },
  { index: '/admin/logs', title: '操作日志', icon: Timer, roles: ['SUPER_ADMIN', 'ADMIN'] },
  { index: '/admin/login-logs', title: '登录日志', icon: Key, roles: ['SUPER_ADMIN', 'ADMIN'] },
  { index: '/admin/news', title: '资讯管理', icon: Reading, roles: ['SUPER_ADMIN', 'ADMIN'] },
  {
    index: '/admin/system',
    title: '系统管理',
    icon: Setting,
    roles: ['SUPER_ADMIN', 'ADMIN'],
    children: [
      { index: '/admin/banner', title: '轮播图管理', icon: Picture, roles: ['SUPER_ADMIN', 'ADMIN'] },
      { index: '/admin/messages', title: '消息管理', icon: Message, roles: ['SUPER_ADMIN', 'ADMIN'] },
      { index: '/admin/settings', title: '网站设置', icon: Setting, roles: ['SUPER_ADMIN', 'ADMIN'] }
    ]
  }
]

// 根据当前用户角色动态过滤菜单
const menuItems = computed(() => {
  const role = userStore.role
  return allMenus
    .filter((item) => item.roles.includes(role))
    .map((item) => {
      if (item.children && item.children.length) {
        return {
          ...item,
          children: item.children.filter((child) => child.roles.includes(role))
        }
      }
      return item
    })
    .filter((item) => !item.children || item.children.length > 0)
})

const activeMenu = computed(() => route.path)

const currentTitle = computed(() => {
  for (const item of menuItems.value) {
    if (item.children && item.children.length) {
      const child = item.children.find((c) => route.path.startsWith(c.index))
      if (child) return child.title
    }
    if (route.path.startsWith(item.index)) {
      return item.title
    }
  }
  return '管理后台'
})

const handleCommand = (cmd) => {
  if (cmd === 'logout') {
    ElMessageBox.confirm('确认退出登录？', '提示').then(() => {
      userStore.logout()
      router.push('/login')
      ElMessage.success('已退出')
    }).catch(() => {})
  } else if (cmd === 'profile') {
    router.push('/admin/profile')
  }
}
</script>

<style scoped>
.admin-layout { height: 100vh; }
.admin-sidebar { background-color: #1e4a36; overflow-y: auto; }
.sidebar-header {
  height: 60px; display: flex; align-items: center; justify-content: center;
  color: #fff; font-size: 18px; font-weight: bold; border-bottom: 1px solid rgba(255,255,255,0.12);
}
.sidebar-title-short { font-size: 14px; }
.admin-header {
  display: flex; align-items: center; justify-content: space-between;
  background: #fff; border-bottom: 1px solid #e5e9e3; padding: 0 20px; height: 60px;
}
.header-left { display: flex; align-items: center; gap: 10px; }
.back-portal { margin-right: 12px; }
.admin-msg-badge { margin-right: 16px; }
.header-right { display: flex; align-items: center; }
.header-title { font-size: 16px; font-weight: 600; color: #2b3a33; }
.user-info { display: flex; align-items: center; gap: 6px; cursor: pointer; color: #7b857d; }
.admin-main { background: var(--fx-bg); padding: 20px; overflow-y: auto; }

/* 菜单覆盖：统一森林绿侧边栏主题（组件 props 生成的背景被 !important 覆盖） */
:deep(.el-menu) {
  border-right: none;
  background-color: #1e4a36 !important;
}
:deep(.el-menu-item),
:deep(.el-sub-menu__title) {
  color: #b9cdc1 !important;
  background-color: #1e4a36 !important;
}
:deep(.el-menu-item:hover),
:deep(.el-sub-menu__title:hover) {
  background-color: rgba(255, 255, 255, 0.08) !important;
}
:deep(.el-menu-item.is-active) {
  color: #e08a3c;
  background-color: rgba(224, 138, 60, 0.14) !important;
}
:deep(.el-sub-menu .el-menu-item) {
  background-color: #173b2b !important;
}
:deep(.el-sub-menu .el-menu-item:hover) {
  background-color: rgba(255, 255, 255, 0.06) !important;
}

/* 移动端抽屉：菜单主题与侧边栏一致 */
:deep(.mobile-drawer .el-drawer__body) {
  padding: 0;
  background-color: #1e4a36;
}
:deep(.mobile-drawer .el-menu) {
  border-right: none;
}

@media (max-width: 768px) {
  .admin-header { padding: 0 12px; }
  .admin-main { padding: 12px; }
  .header-title { font-size: 14px; }
  .user-info > .el-icon:first-child { display: none; }

  /* 表格横向滚动 */
  :deep(.table-wrap) {
    width: 100%;
    overflow-x: auto;
    -webkit-overflow-scrolling: touch;
  }

  /* 筛选两列 */
  :deep(.filter-grid-mobile) {
    display: grid !important;
    grid-template-columns: 1fr 1fr !important;
    gap: 8px;
  }
  :deep(.filter-grid-mobile .el-form-item) {
    margin-right: 0;
    margin-bottom: 8px;
  }
  :deep(.filter-grid-mobile .el-form-item__content),
  :deep(.filter-grid-mobile .el-select),
  :deep(.filter-grid-mobile .el-input) {
    width: 100%;
  }

  /* 弹窗触控 */
  :deep(.el-dialog) {
    margin: 8px auto !important;
  }
  :deep(.mobile-full-dialog) {
    --el-dialog-padding-primary: 12px;
  }

  /* 主操作按钮加大 */
  :deep(.mobile-primary-btn),
  :deep(.el-button--primary:not(.is-link):not(.is-text)) {
    min-height: 40px;
  }

  /* 分页 */
  :deep(.el-pagination) {
    margin-top: 8px;
    flex-wrap: wrap;
  }
}

.admin-sidebar {
  background: #22332c !important;
}
:deep(.el-menu) {
  background: transparent;
  border-right: none;
}
:deep(.el-menu-item.is-active) {
  background: rgba(91,184,146,0.25) !important;
  color: #b8e6cf !important;
}
:deep(.el-menu-item:hover) {
  background: rgba(91,184,146,0.12) !important;
}
.admin-header {
  background: var(--card);
  box-shadow: 0 2px 10px rgba(0,0,0,0.05);
}
.admin-main {
  background: var(--bg);
}

</style>
