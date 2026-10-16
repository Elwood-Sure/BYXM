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
      <div class="about-page">
        <el-card class="about-card" shadow="never" v-loading="loading">
          <div class="about-content">
            <div class="about-icon">🐾</div>
            <h2 class="about-title">{{ config.platformName || '流浪动物救助领养平台' }}</h2>
            <p class="about-version">版本号 v{{ config.version || '1.0.0' }}</p>

            <div class="about-desc">
              <p>{{ config.description || '流浪动物救助领养平台致力于为流浪动物提供一个温暖的家。我们连接爱心人士与救助机构，通过线上领养、救助上报、资讯传播等方式，让更多流浪动物得到关爱与帮助。' }}</p>
            </div>

            <el-divider />

            <div class="about-info">
              <div class="info-item">
                <el-icon><Phone /></el-icon>
                <span class="info-label">联系电话</span>
                <span class="info-value">{{ config.contactPhone || '400-123-4567' }}</span>
              </div>
              <div class="info-item">
                <el-icon><Message /></el-icon>
                <span class="info-label">联系邮箱</span>
                <span class="info-value">{{ config.contactEmail || 'contact@example.com' }}</span>
              </div>
              <div class="info-item">
                <el-icon><Location /></el-icon>
                <span class="info-label">联系地址</span>
                <span class="info-value">{{ config.contactAddress || '北京市朝阳区XX路XX号' }}</span>
              </div>
              <div class="info-item">
                <el-icon><Document /></el-icon>
                <span class="info-label">ICP备案号</span>
                <span class="info-value">{{ config.icp || '京ICP备XXXXXXXX号' }}</span>
              </div>
            </div>
          </div>
        </el-card>
      </div>
    </el-main>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { Phone, Message, Location, Document } from '@element-plus/icons-vue'
import { getAllConfigApi } from '@/api/config'

const loading = ref(false)
const config = reactive({
  platformName: '',
  version: '',
  description: '',
  contactPhone: '',
  contactEmail: '',
  contactAddress: '',
  icp: ''
})

async function fetchConfig() {
  loading.value = true
  try {
    const res = await getAllConfigApi()
    if (res.code === 200 && res.data) {
      const data = res.data
      config.platformName = data.platformName || data.siteName || ''
      config.version = data.version || ''
      config.description = data.description || data.platformDesc || ''
      config.contactPhone = data.contactPhone || data.phone || ''
      config.contactEmail = data.contactEmail || data.email || ''
      config.contactAddress = data.contactAddress || data.address || ''
      config.icp = data.icp || data.icpRecord || ''
    }
  } catch (error) {
    console.error('获取配置信息失败:', error)
  } finally {
    loading.value = false
  }
}

onMounted(fetchConfig)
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
  color: #409eff;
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
.about-page {
  padding: 40px 0;
}
.about-card {
  max-width: 600px;
  margin: 0 auto;
}
.about-content {
  text-align: center;
  padding: 20px 0;
}
.about-icon {
  font-size: 64px;
  margin-bottom: 16px;
}
.about-title {
  font-size: 24px;
  color: #303133;
  margin: 0 0 8px 0;
}
.about-version {
  color: #909399;
  font-size: 14px;
  margin: 0 0 24px 0;
}
.about-desc {
  text-align: left;
  color: #606266;
  font-size: 14px;
  line-height: 1.8;
  margin-bottom: 16px;
}
.about-desc p {
  margin: 0;
  text-indent: 2em;
}
.about-info {
  text-align: left;
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.info-item {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 14px;
}
.info-item .el-icon {
  color: #409eff;
  font-size: 18px;
  flex-shrink: 0;
}
.info-label {
  color: #909399;
  width: 80px;
  flex-shrink: 0;
}
.info-value {
  color: #303133;
  flex: 1;
}
</style>
