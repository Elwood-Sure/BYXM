<template>
  <div class="page">
    <van-nav-bar title="个人中心" placeholder />
    <!-- 用户信息 -->
    <div class="user-header">
      <div class="avatar">
        <van-image :src="assetUrl(userStore.userInfo?.avatarUrl || '')" width="60" height="60" round />
      </div>
      <div class="user-name">{{ userStore.userInfo?.username || '未登录' }}</div>
    </div>

    <!-- 功能菜单 -->
    <van-cell-group inset class="menu-group">
      <van-cell title="我的预约日程" icon="calendar-o" is-link to="/schedule" />
      <van-cell title="消息通知" icon="bell-o" is-link to="/messages">
        <template #value>
          <van-badge v-if="unreadCount > 0" :content="unreadCount > 99 ? '99+' : unreadCount" />
          <span v-else style="color:#969799;font-size:12px">查看</span>
        </template>
      </van-cell>
      <van-cell title="我的申请" is-link to="/profile/adoptions" />
      <van-cell title="我的救助" is-link to="/profile/rescues" />
      <van-cell title="个人信息" is-link to="/profile/edit" />
      <van-cell title="修改密码" is-link to="/profile/password" />
      <van-cell title="设置" icon="setting-o" is-link to="/settings" />
    </van-cell-group>

    <!-- 退出登录 -->
    <div class="logout-wrapper">
      <van-button round block type="danger" @click="handleLogout" v-if="userStore.isLoggedIn">
        退出登录
      </van-button>
      <van-button round block type="primary" to="/portal/" v-else>
        去登录
      </van-button>
    </div>
  </div>
</template>

<script setup>
function goPortal() { window.location.href = '/portal/' }

import { onMounted } from 'vue'
import { useUserStore } from '@/stores/user'
import { useRouter } from 'vue-router'
import { showDialog } from 'vant'
import { assetUrl } from '@/utils/assetUrl'

const userStore = useUserStore()
const router = useRouter()

function handleLogout() {
  showDialog({
    title: '提示',
    message: '确定要退出登录吗？'
  }).then(() => {
    userStore.logout()
    goPortal()
  }).catch(() => {})
}

const unreadCount = ref(0)

onMounted(() => {
  if (userStore.isLoggedIn && !userStore.userInfo) {
    userStore.fetchUserInfo()
  }
})
</script>

<style scoped>
.user-header {
  display: flex;
  align-items: center;
  padding: 24px 16px;
  background: linear-gradient(135deg, #1e4a36, #2f6b4f);
  color: #fff;
}
.user-name {
  margin-left: 16px;
  font-size: 18px;
  font-weight: bold;
}
.menu-group {
  margin-top: 16px;
}
.logout-wrapper {
  padding: 24px 16px;
}

.page { background: var(--bg); min-height: 100vh; padding-bottom: 64px; }
:deep(.van-cell-group) {
  border-radius: var(--radius);
  overflow: hidden;
  margin: 12px;
}

</style>