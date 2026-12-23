<template>
  <div class="page">
    <van-nav-bar title="设置" left-text="返回" left-arrow @click-left="$router.back()" placeholder />

    <!-- 账号设置 -->
    <van-cell-group inset class="settings-group">
      <van-cell title="修改密码" is-link to="/profile/password" />
    </van-cell-group>

    <!-- 通用设置 -->
    <van-cell-group inset class="settings-group">
      <van-cell title="清除缓存" is-link @click="handleClearCache">
        <template #right-text>
          <span class="cache-size">{{ cacheSize }}</span>
        </template>
      </van-cell>
      <van-cell title="关于我们" is-link to="/about" />
      <van-cell title="用户协议" is-link to="/agreement?type=user" />
      <van-cell title="隐私政策" is-link to="/agreement?type=privacy" />
    </van-cell-group>

    <!-- 退出登录 -->
    <div class="logout-wrapper">
      <van-button round block type="danger" @click="handleLogout">
        退出登录
      </van-button>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { showDialog, showToast } from 'vant'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()

const TOKEN_KEY = 'stray_animal_token_h5'

// 统计本端业务缓存实际占用（localStorage 按 UTF-16，每字符 2 字节）
function calcCacheSize() {
  let bytes = 0
  Object.keys(localStorage).forEach((k) => {
    if (k.startsWith('stray_animal_') && k !== TOKEN_KEY) {
      bytes += (k.length + (localStorage.getItem(k) || '').length) * 2
    }
  })
  if (bytes === 0) return '0 KB'
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / 1024 / 1024).toFixed(2)} MB`
}

const cacheSize = ref(calcCacheSize())

function handleClearCache() {
  showDialog({
    title: '提示',
    message: '确定要清除缓存吗？'
  }).then(() => {
    // 清除业务缓存 key，保留登录 token
    Object.keys(localStorage)
      .filter((k) => k.startsWith('stray_animal_') && k !== TOKEN_KEY)
      .forEach((k) => localStorage.removeItem(k))
    cacheSize.value = calcCacheSize()
    showToast('缓存已清除')
  }).catch(() => {})
}

function handleLogout() {
  showDialog({
    title: '提示',
    message: '确定要退出登录吗？'
  }).then(() => {
    userStore.logout()
    router.replace('/login')
  }).catch(() => {})
}
</script>

<style scoped>
.settings-group {
  margin-top: 16px;
}
.cache-size {
  color: #969799;
  font-size: 14px;
}
.logout-wrapper {
  padding: 24px 16px;
  margin-top: 24px;
}
</style>
