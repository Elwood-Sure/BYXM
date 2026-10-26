<template>
  <div class="page">
    <!-- 顶部导航 -->
    <el-header class="pc-header">
      <div class="header-container">
        <h1 class="logo" @click="$router.push('/')">流浪动物救助领养平台</h1>
        <div class="header-menu">
          <el-button text @click="$router.push('/')">首页</el-button>
          <el-button text @click="$router.push('/animals')">动物列表</el-button>
          <el-button text type="primary" @click="$router.push('/news')">救助资讯</el-button>
          <el-button text @click="$router.push('/rescue/report')">救助上报</el-button>
          <el-button v-if="!userStore.isLoggedIn" text @click="goPortal">登录</el-button>
          <el-button v-if="!userStore.isLoggedIn" text type="primary" @click="goPortal">注册</el-button>
          <el-dropdown v-else trigger="click">
            <span class="user-dropdown">
              {{ userStore.userInfo?.username || '用户' }}
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="$router.push('/profile')">个人中心</el-dropdown-item>
                <el-dropdown-item @click="handleLogout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
    </el-header>

    <el-main class="main-content">
      <el-page-header class="page-header" @back="$router.back()">
        <template #content>
          <span class="back-label">资讯详情</span>
        </template>
      </el-page-header>

      <!-- 加载中 -->
      <div v-loading="loading" class="detail-box">
        <!-- 错误 -->
        <el-result v-if="error" icon="error" title="加载失败" sub-title="资讯加载失败，请稍后重试">
          <template #extra>
            <el-button type="primary" @click="fetchDetail">重新加载</el-button>
          </template>
        </el-result>

        <!-- 空数据 -->
        <el-empty v-else-if="!loading && !news" description="资讯不存在或已下架" />

        <!-- 内容 -->
        <template v-else-if="news">
          <div class="news-title-row">
            <h1 class="news-title">{{ news.title }}</h1>
            <el-button :icon="Share" @click="handleShare">分享</el-button>
          </div>
          <div class="news-meta">
            <el-tag size="small">{{ news.author || '平台' }}</el-tag>
            <span class="news-date">{{ formatDateTime(news.createTime) }}</span>
          </div>
          <el-image
            v-if="news.coverUrl"
            :src="assetUrl(news.coverUrl)"
            fit="cover"
            class="news-cover"
          >
            <template #error>
              <div class="image-placeholder">
                <el-icon><Picture /></el-icon>
              </div>
            </template>
          </el-image>
          <div class="news-body" v-html="sanitizeHtml(news.content)"></div>
        </template>
      </div>
    </el-main>

    <el-footer>
      <p>&copy; 2026 流浪动物救助领养平台</p>
    </el-footer>

    <!-- 分享弹窗 -->
    <ShareDialog
      v-model="shareVisible"
      :share-url="shareUrl"
      :share-title="shareTitle"
      :share-desc="shareDesc"
    />
  </div>
</template>

<script setup>
function goPortal() { window.location.href = '/portal/' }

import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { getNewsDetailApi } from '@/api/news'
import { formatDateTime } from '@/utils/format'
import { ElMessageBox } from 'element-plus'
import { ArrowDown, Picture, Share } from '@element-plus/icons-vue'
import { assetUrl } from '@/utils/assetUrl'
import { sanitizeHtml } from '@/utils/sanitize'
import ShareDialog from '@/components/ShareDialog.vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const error = ref(false)
const news = ref(null)

// 分享相关
const shareVisible = ref(false)
const shareUrl = computed(() => window.location.href)
const shareTitle = computed(() => news.value?.title || '流浪动物救助领养平台')
const shareDesc = computed(() => {
  if (!news.value?.content) return '快来看看这篇资讯吧'
  // 提取纯文本前 80 字作为摘要
  const text = news.value.content.replace(/<[^>]+>/g, '').trim()
  return text.length > 80 ? text.slice(0, 80) + '...' : text
})

function handleShare() {
  shareVisible.value = true
}

function fetchDetail() {
  loading.value = true
  error.value = false
  getNewsDetailApi(route.params.id)
    .then((res) => {
      if (res.code === 200) {
        news.value = res.data
      } else {
        error.value = true
      }
    })
    .catch(() => {
      error.value = true
    })
    .finally(() => {
      loading.value = false
    })
}

function handleLogout() {
  ElMessageBox.confirm('确定要退出登录吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    userStore.logout()
    goPortal()
  }).catch(() => {})
}

onMounted(fetchDetail)
</script>

<style scoped>
.pc-header {
  background: #fff;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  height: 60px;
}
.header-container {
  max-width: 1200px;
  margin: 0 auto;
  display: flex;
  justify-content: space-between;
  align-items: center;
  height: 100%;
}
.logo {
  font-size: 20px;
  cursor: pointer;
  color: #2f6b4f;
}
.header-menu {
  display: flex;
  align-items: center;
  gap: 8px;
}
.user-dropdown {
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 4px;
}
.main-content {
  max-width: 1000px;
  margin: 0 auto;
}
.page-header {
  padding-top: 24px;
}
.back-label {
  font-weight: bold;
}
.detail-box {
  min-height: 400px;
  margin-top: 20px;
}
.news-title {
  font-size: 28px;
  line-height: 1.4;
  margin-bottom: 12px;
  flex: 1;
}
.news-title-row {
  display: flex;
  align-items: flex-start;
  gap: 16px;
  margin-bottom: 12px;
}
.news-title-row .news-title {
  margin-bottom: 0;
}
.news-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 20px;
}
.news-date {
  color: #909399;
  font-size: 13px;
}
.news-cover {
  width: 100%;
  height: 300px;
  margin-bottom: 24px;
}
.image-placeholder {
  height: 300px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f5f7fa;
  font-size: 48px;
  color: #c0c4cc;
}
.news-body {
  font-size: 15px;
  line-height: 1.9;
  color: #303133;
}
.news-body :deep(p) {
  margin: 0 0 16px 0;
  word-break: break-word;
}
.news-body :deep(h1),
.news-body :deep(h2),
.news-body :deep(h3),
.news-body :deep(h4),
.news-body :deep(h5),
.news-body :deep(h6) {
  margin: 24px 0 12px 0;
  font-weight: bold;
  line-height: 1.5;
}
.news-body :deep(h1) { font-size: 24px; }
.news-body :deep(h2) { font-size: 22px; }
.news-body :deep(h3) { font-size: 20px; }
.news-body :deep(h4) { font-size: 18px; }
.news-body :deep(h5) { font-size: 16px; }
.news-body :deep(h6) { font-size: 15px; }
.news-body :deep(img) {
  max-width: 100%;
  height: auto;
  border-radius: 4px;
  margin: 8px 0;
}
.news-body :deep(ul),
.news-body :deep(ol) {
  margin: 0 0 16px 0;
  padding-left: 24px;
}
.news-body :deep(li) {
  margin-bottom: 6px;
  line-height: 1.9;
}
.news-body :deep(blockquote) {
  margin: 16px 0;
  padding: 12px 16px;
  border-left: 4px solid #2f6b4f;
  background: #ecf5ff;
  color: #606266;
  border-radius: 0 4px 4px 0;
}
.news-body :deep(code) {
  background: #f5f7fa;
  padding: 2px 6px;
  border-radius: 3px;
  font-size: 14px;
  font-family: Consolas, Monaco, 'Courier New', monospace;
  color: #e6a23c;
}
.news-body :deep(pre) {
  background: #f5f7fa;
  padding: 12px 16px;
  border-radius: 4px;
  overflow-x: auto;
  margin: 16px 0;
}
.news-body :deep(pre code) {
  background: transparent;
  padding: 0;
  color: #303133;
}
.news-body :deep(a) {
  color: #2f6b4f;
  text-decoration: none;
}
.news-body :deep(a:hover) {
  text-decoration: underline;
}
.news-body :deep(table) {
  width: 100%;
  border-collapse: collapse;
  margin: 16px 0;
}
.news-body :deep(table th),
.news-body :deep(table td) {
  border: 1px solid #dcdfe6;
  padding: 8px 12px;
  text-align: left;
}
.news-body :deep(table th) {
  background: #f5f7fa;
  font-weight: bold;
}
.news-body :deep(hr) {
  border: none;
  border-top: 1px solid #ebeef5;
  margin: 20px 0;
}
.el-footer {
  text-align: center;
  color: #909399;
  margin-top: 40px;
  padding: 20px;
  border-top: 1px solid #ebeef5;
}
</style>