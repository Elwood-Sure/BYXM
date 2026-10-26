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
      <div class="section-header">
        <h2>救助资讯</h2>
      </div>

      <!-- 搜索栏 -->
      <div class="search-bar">
        <el-input
          v-model="keyword"
          placeholder="搜索资讯标题/内容"
          clearable
          style="max-width: 360px"
          @clear="handleSearch"
          @keyup.enter="handleSearch"
        >
          <template #append>
            <el-button :icon="Search" @click="handleSearch" />
          </template>
        </el-input>
      </div>

      <!-- 分类标签 -->
      <div class="category-tabs">
        <el-tag
          v-for="cat in categories"
          :key="cat.value"
          :type="activeCategory === cat.value ? 'primary' : 'info'"
          :effect="activeCategory === cat.value ? 'dark' : 'plain'"
          class="category-tag"
          @click="handleCategoryChange(cat.value)"
        >
          {{ cat.label }}
        </el-tag>
      </div>

      <!-- 加载中 -->
      <div v-loading="loading" class="news-box">
        <!-- 错误 -->
        <el-result v-if="error" icon="error" title="加载失败" sub-title="资讯加载失败，请稍后重试">
          <template #extra>
            <el-button type="primary" @click="fetchList">重新加载</el-button>
          </template>
        </el-result>

        <!-- 空数据 -->
        <el-empty v-else-if="!loading && newsList.length === 0" description="暂无资讯" />

        <!-- 列表 -->
        <div v-else class="news-list">
          <el-card
            v-for="item in newsList"
            :key="item.id"
            class="news-card"
            shadow="hover"
            @click="goDetail(item.id)"
          >
            <div class="news-body">
              <el-image
                v-if="item.coverUrl"
                :src="assetUrl(item.coverUrl)"
                fit="cover"
                class="news-cover"
              >
                <template #error>
                  <div class="image-placeholder">
                    <el-icon><Picture /></el-icon>
                  </div>
                </template>
              </el-image>
              <div class="news-info">
                <h3 class="news-title">{{ item.title }}</h3>
                <p class="news-summary">{{ item.summary || '暂无摘要' }}</p>
                <div class="news-meta">
                  <el-tag size="small">{{ item.author || '平台' }}</el-tag>
                  <span class="news-date">{{ formatDate(item.createTime) }}</span>
                </div>
              </div>
            </div>
          </el-card>
        </div>
      </div>
    </el-main>

    <div class="pagination-wrapper" v-if="total > 0">
      <el-pagination
        v-model:current-page="page"
        v-model:page-size="size"
        :total="total"
        :page-sizes="[10, 20, 30]"
        layout="total, sizes, prev, pager, next"
        @size-change="fetchList"
        @current-change="fetchList"
      />
    </div>

    <el-footer>
      <p>&copy; 2026 流浪动物救助领养平台</p>
    </el-footer>
  </div>
</template>

<script setup>
function goPortal() { window.location.href = '/portal/' }

import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { getNewsListApi } from '@/api/news'
import { formatDate } from '@/utils/format'
import { ElMessageBox } from 'element-plus'
import { ArrowDown, Picture, Search } from '@element-plus/icons-vue'
import { assetUrl } from '@/utils/assetUrl'

const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const error = ref(false)
const newsList = ref([])
const page = ref(1)
const size = ref(10)
const total = ref(0)
const keyword = ref('')
const activeCategory = ref('')

const categories = [
  { label: '全部', value: '' },
  { label: '救助知识', value: '救助知识' },
  { label: '领养指南', value: '领养指南' },
  { label: '平台公告', value: '平台公告' },
  { label: '成功案例', value: '成功案例' }
]

function handleSearch() {
  page.value = 1
  fetchList()
}

function handleCategoryChange(category) {
  activeCategory.value = category
  page.value = 1
  fetchList()
}

function fetchList() {
  loading.value = true
  error.value = false
  const params = { page: page.value, size: size.value }
  if (keyword.value) params.keyword = keyword.value
  if (activeCategory.value) params.category = activeCategory.value
  getNewsListApi(params)
    .then((res) => {
      if (res.code === 200) {
        newsList.value = res.data.records
        total.value = res.data.total || 0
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

function goDetail(id) {
  router.push(`/news/${id}`)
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

onMounted(fetchList)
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
  max-width: 1200px;
  margin: 0 auto;
}
.section-header {
  margin-bottom: 20px;
  padding: 20px 0 0;
}
.section-header h2 {
  font-size: 24px;
}
.search-bar {
  margin-bottom: 16px;
  display: flex;
  justify-content: flex-end;
}
.category-tabs {
  display: flex;
  gap: 10px;
  margin-bottom: 20px;
  flex-wrap: wrap;
}
.category-tag {
  cursor: pointer;
  font-size: 14px;
  padding: 6px 16px;
  transition: all 0.2s;
}
.category-tag:hover {
  opacity: 0.85;
}
.news-box {
  min-height: 400px;
}
.news-list {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 20px;
}
.news-card {
  cursor: pointer;
  margin-bottom: 20px;
}
.news-body {
  display: flex;
  gap: 16px;
}
.news-cover {
  width: 120px;
  height: 120px;
  flex-shrink: 0;
}
.image-placeholder {
  height: 120px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f5f7fa;
  font-size: 32px;
  color: #c0c4cc;
}
.news-info {
  flex: 1;
}
.news-title {
  font-size: 16px;
  margin-bottom: 8px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.news-summary {
  color: #909399;
  font-size: 13px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  margin-bottom: 10px;
}
.news-meta {
  display: flex;
  align-items: center;
  gap: 12px;
}
.news-date {
  color: #c0c4cc;
  font-size: 13px;
}
.pagination-wrapper {
  display: flex;
  justify-content: center;
  margin-top: 20px;
}
.el-footer {
  text-align: center;
  color: #909399;
  margin-top: 40px;
  padding: 20px;
  border-top: 1px solid #ebeef5;
}
</style>