<template>
  <el-header class="pc-header">
    <div class="header-container">
      <h1 class="logo" @click="$router.push('/')">
        <img v-if="siteLogo" :src="assetUrl(siteLogo)" class="logo-img" alt="logo" />
        <span v-else class="logo-icon">🐾</span>
        流浪动物救助领养平台
      </h1>
      <div class="header-menu">
        <el-button text @click="$router.push('/')">首页</el-button>
        <el-button text @click="$router.push('/animals')">动物列表</el-button>
        <el-button text @click="$router.push('/news')">救助资讯</el-button>
        <el-button text @click="$router.push('/rescue/report')">救助上报</el-button>
        <el-button text @click="$router.push('/volunteer')">志愿者</el-button>
        <template v-if="!userStore.isLoggedIn">
          <el-button text @click="goPortal">登录</el-button>
          <el-button text type="primary" @click="goPortal">登录</el-button>
        </template>
        <template v-else>
          <!-- 消息通知入口 -->
          <el-popover
            placement="bottom-end"
            :width="360"
            trigger="click"
            popper-class="message-popover"
            @show="handlePopoverShow"
          >
            <template #reference>
              <div class="message-bell">
                <el-badge :value="unreadCount" :hidden="unreadCount === 0" :max="99">
                  <el-icon :size="20" class="bell-icon"><Bell /></el-icon>
                </el-badge>
              </div>
            </template>
            <div class="message-panel">
              <div class="panel-header">
                <span class="panel-title">消息通知</span>
                <el-button type="primary" link size="small" @click="handleMarkAllRead">
                  全部已读
                </el-button>
              </div>
              <div class="panel-list" v-loading="recentLoading">
                <template v-if="recentMessages.length > 0">
                  <div
                    v-for="msg in recentMessages"
                    :key="msg.id"
                    class="panel-item"
                    :class="{ 'is-unread': !msg.isRead }"
                    @click="handleMessageClick(msg)"
                  >
                    <div class="item-dot" v-if="!msg.isRead"></div>
                    <div class="item-content">
                      <div class="item-title">{{ msg.title }}</div>
                      <div class="item-time">{{ formatDateTime(msg.createTime) }}</div>
                    </div>
                  </div>
                </template>
                <el-empty v-else description="暂无消息" :image-size="60" />
              </div>
              <div class="panel-footer">
                <el-button type="primary" link @click="goToMessageCenter">
                  查看全部
                  <el-icon><ArrowRight /></el-icon>
                </el-button>
              </div>
            </div>
          </el-popover>

          <el-dropdown trigger="click">
            <span class="user-dropdown">
              <el-avatar :size="28" :src="assetUrl(userStore.userInfo?.avatarUrl || '')">
                {{ (userStore.userInfo?.username || '用').charAt(0) }}
              </el-avatar>
              <span class="username">{{ userStore.userInfo?.username || '用户' }}</span>
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="$router.push('/profile')">
                  <el-icon><User /></el-icon>个人中心
                </el-dropdown-item>
                <el-dropdown-item @click="$router.push('/messages')">
                  <el-icon><Bell /></el-icon>消息中心
                </el-dropdown-item>
                <el-dropdown-item @click="$router.push('/settings')">
                  <el-icon><Setting /></el-icon>个人设置
                </el-dropdown-item>
                <el-dropdown-item divided @click="handleLogout">
                  <el-icon><SwitchButton /></el-icon>退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </template>
      </div>
    </div>
  </el-header>
</template>

<script setup>
function goPortal() { window.location.href = '/portal/' }

import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ArrowDown,
  ArrowRight,
  User,
  Bell,
  Setting,
  SwitchButton
} from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import {
  getUnreadCountApi,
  getMessageListApi,
  markAllReadApi,
  markReadApi
} from '@/api/message'
import { formatDateTime } from '@/utils/format'
import { assetUrl } from '@/utils/assetUrl'
import { getAllConfigApi } from '@/api/config'

const router = useRouter()
const userStore = useUserStore()

const unreadCount = ref(0)
const siteLogo = ref('')
const recentMessages = ref([])
const recentLoading = ref(false)

function handleLogout() {
  ElMessageBox.confirm('确定要退出登录吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  })
    .then(() => {
      userStore.logout()
      ElMessage.success('已退出登录')
      goPortal()
    })
    .catch(() => {})
}

async function fetchUnreadCount() {
  if (!userStore.isLoggedIn) return
  try {
    const res = await getUnreadCountApi()
    if (res.code === 200) {
      unreadCount.value = res.data?.total || 0
    }
  } catch (error) {
    console.error('获取未读数失败:', error)
  }
}

async function fetchRecentMessages() {
  if (!userStore.isLoggedIn) return
  recentLoading.value = true
  try {
    const res = await getMessageListApi({ page: 1, size: 5 })
    if (res.code === 200) {
      recentMessages.value = res.data?.records || []
    }
  } catch (error) {
    console.error('获取最近消息失败:', error)
  } finally {
    recentLoading.value = false
  }
}

function handlePopoverShow() {
  fetchRecentMessages()
}

function handleMessageClick(msg) {
  // 标记已读
  if (!msg.isRead) {
    markReadApi(msg.id)
      .then(() => {
        msg.isRead = true
        if (unreadCount.value > 0) unreadCount.value--
      })
      .catch(() => {})
  }
  // 跳转到消息中心
  goToMessageCenter()
}

function goToMessageCenter() {
  router.push('/messages')
}

async function handleMarkAllRead() {
  try {
    const res = await markAllReadApi()
    if (res.code === 200) {
      recentMessages.value.forEach((m) => (m.isRead = true))
      unreadCount.value = 0
      ElMessage.success('全部标记为已读')
    }
  } catch (error) {
    console.error('全部已读失败:', error)
  }
}

onMounted(() => {
  getAllConfigApi().then((res) => {
    if (res.code === 200 && res.data?.site_logo) {
      siteLogo.value = res.data.site_logo
    }
  }).catch(() => {})
  if (userStore.isLoggedIn && !userStore.userInfo) {
    userStore.fetchUserInfo()
  }
  if (userStore.isLoggedIn) {
    fetchUnreadCount()
  }
})
</script>

<style scoped>
.pc-header {
  background: #fff;
  border-bottom: 1px solid #e5e9e3;
  box-shadow: 0 2px 10px rgba(46, 75, 61, 0.06);
  padding: 0;
  height: 64px;
  position: sticky;
  top: 0;
  z-index: 100;
}
.header-container {
  max-width: 1200px;
  margin: 0 auto;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
}
.logo {
  margin: 0;
  font-size: 20px;
  font-weight: 700;
  color: var(--fx-primary);
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 8px;
}
.logo-icon {
  font-size: 24px;
}
.logo-img {
  height: 32px;
  width: 32px;
  object-fit: contain;
  border-radius: 6px;
}
.header-menu {
  display: flex;
  align-items: center;
  gap: 8px;
}
.message-bell {
  cursor: pointer;
  padding: 4px 12px;
  border-radius: 4px;
  transition: background 0.2s;
}
.message-bell:hover {
  background: #eef2ee;
}
.bell-icon {
  color: #7b857d;
}
.user-dropdown {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  padding: 4px 8px;
  border-radius: 4px;
  transition: background 0.2s;
}
.user-dropdown:hover {
  background: #eef2ee;
}
.username {
  font-size: 14px;
  color: #7b857d;
  max-width: 100px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* 消息面板样式 */
:deep(.message-popover) {
  padding: 0;
}
.message-panel {
  display: flex;
  flex-direction: column;
  max-height: 400px;
}
.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
  border-bottom: 1px solid #e5e9e3;
}
.panel-title {
  font-size: 15px;
  font-weight: 600;
  color: #2b3a33;
}
.panel-list {
  flex: 1;
  overflow-y: auto;
  max-height: 280px;
}
.panel-item {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  padding: 10px 16px;
  cursor: pointer;
  transition: background 0.2s;
  border-bottom: 1px solid #f1f3f0;
}
.panel-item:last-child {
  border-bottom: none;
}
.panel-item:hover {
  background: #f6f7f5;
}
.panel-item.is-unread {
  background: #e7f0ea;
}
.item-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #c4553d;
  margin-top: 6px;
  flex-shrink: 0;
}
.item-content {
  flex: 1;
  min-width: 0;
}
.item-title {
  font-size: 14px;
  color: #2b3a33;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  margin-bottom: 4px;
}
.item-time {
  font-size: 12px;
  color: #7b857d;
}
.panel-footer {
  padding: 10px 16px;
  border-top: 1px solid #e5e9e3;
  text-align: center;
}
</style>
