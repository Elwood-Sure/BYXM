<template>
  <div class="page">
    <el-header class="pc-header">
      <div class="header-container">
        <h1 class="logo" @click="$router.push('/')">
          <span class="logo-icon">🐾</span>
          流浪动物救助领养平台
        </h1>
        <div class="header-menu">
          <el-button text @click="$router.push('/')">首页</el-button>
        </div>
      </div>
    </el-header>

    <el-main class="main-content">
      <div class="settings-page">
        <h2 class="page-title">账号设置</h2>

        <!-- 账号安全 -->
        <el-card class="settings-card" shadow="never">
          <template #header>
            <div class="card-header">
              <el-icon :size="18"><Lock /></el-icon>
              <span>账号安全</span>
            </div>
          </template>
          <div class="setting-item">
            <div class="setting-info">
              <span class="setting-label">修改密码</span>
              <span class="setting-desc">定期修改密码，保障账号安全</span>
            </div>
            <el-button type="primary" @click="$router.push('/profile/password')">
              去修改
              <el-icon><ArrowRight /></el-icon>
            </el-button>
          </div>
        </el-card>

        <!-- 其他设置 -->
        <el-card class="settings-card" shadow="never">
          <template #header>
            <div class="card-header">
              <el-icon :size="18"><Setting /></el-icon>
              <span>其他</span>
            </div>
          </template>
          <div class="setting-item">
            <div class="setting-info">
              <span class="setting-label">清除缓存</span>
              <span class="setting-desc">清除本地缓存数据，释放存储空间</span>
            </div>
            <el-button @click="handleClearCache">
              清除
              <el-icon><Delete /></el-icon>
            </el-button>
          </div>
          <div class="setting-item">
            <div class="setting-info">
              <span class="setting-label">关于我们</span>
              <span class="setting-desc">了解平台信息</span>
            </div>
            <el-button type="primary" link @click="$router.push('/about')">
              查看
              <el-icon><ArrowRight /></el-icon>
            </el-button>
          </div>
          <div class="setting-item">
            <div class="setting-info">
              <span class="setting-label">用户协议</span>
              <span class="setting-desc">平台用户服务协议</span>
            </div>
            <el-button type="primary" link @click="$router.push('/agreement?type=user')">
              查看
              <el-icon><ArrowRight /></el-icon>
            </el-button>
          </div>
          <div class="setting-item">
            <div class="setting-info">
              <span class="setting-label">隐私政策</span>
              <span class="setting-desc">平台隐私保护政策</span>
            </div>
            <el-button type="primary" link @click="$router.push('/agreement?type=privacy')">
              查看
              <el-icon><ArrowRight /></el-icon>
            </el-button>
          </div>
        </el-card>

        <!-- 退出登录 -->
        <div class="logout-section">
          <el-button type="danger" size="large" @click="handleLogout">
            <el-icon><SwitchButton /></el-icon>
            退出登录
          </el-button>
        </div>
      </div>
    </el-main>
  </div>
</template>

<script setup>
function goPortal() { window.location.href = '/portal/' }

import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Lock, Setting, ArrowRight, Delete, SwitchButton } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()

function handleClearCache() {
  ElMessageBox.confirm('确定要清除本地缓存吗？清除后部分数据需要重新加载。', '提示', {
    confirmButtonText: '确定清除',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    try {
      // 只清 PC 端业务缓存，保留登录 token 与其它端 token
      Object.keys(localStorage)
        .filter((k) => k.startsWith('stray_animal_') && k !== 'stray_animal_token_pc')
        .forEach((k) => localStorage.removeItem(k))
      sessionStorage.clear()
      ElMessage.success('缓存清除成功')
    } catch (error) {
      ElMessage.error('缓存清除失败')
    }
  }).catch(() => {})
}

function handleLogout() {
  ElMessageBox.confirm('确定要退出登录吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    userStore.logout()
    ElMessage.success('已退出登录')
    goPortal()
  }).catch(() => {})
}
</script>

<style scoped>
.pc-header {
  background: #fff;
  border-bottom: 1px solid #e4e7ed;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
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
  color: #2f6b4f;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 8px;
}
.logo-icon {
  font-size: 24px;
}
.header-menu {
  display: flex;
  align-items: center;
  gap: 8px;
}
.main-content {
  max-width: 800px;
  margin: 0 auto;
  padding: 24px;
}
.settings-page {
  padding: 20px 0;
}
.page-title {
  font-size: 22px;
  margin: 0 0 20px 0;
  color: #303133;
}
.settings-card {
  margin-bottom: 20px;
}
.card-header {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
  color: #303133;
}
.setting-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 0;
  border-bottom: 1px solid #f0f0f0;
}
.setting-item:last-child {
  border-bottom: none;
  padding-bottom: 0;
}
.setting-item:first-child {
  padding-top: 0;
}
.setting-info {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.setting-label {
  font-size: 15px;
  color: #303133;
  font-weight: 500;
}
.setting-desc {
  font-size: 13px;
  color: #909399;
}
.logout-section {
  margin-top: 32px;
  text-align: center;
}
.logout-section .el-button {
  width: 200px;
}
</style>
