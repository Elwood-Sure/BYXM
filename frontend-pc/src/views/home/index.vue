<template>
  <div class="page">
    <!-- 顶部导航 -->
    <el-header class="pc-header">
      <div class="header-container">
        <h1 class="logo" @click="$router.push('/')">流浪动物救助领养平台</h1>
        <div class="header-menu">
          <el-button text @click="$router.push('/animals')">动物列表</el-button>
          <el-button text @click="$router.push('/news')">救助资讯</el-button>
          <el-button text @click="$router.push('/rescue/report')">救助上报</el-button>
          <el-button v-if="!userStore.isLoggedIn" text @click="$router.push('/login')">登录</el-button>
          <el-button v-if="!userStore.isLoggedIn" text type="primary" @click="$router.push('/register')">注册</el-button>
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

    <!-- 轮播 -->
    <div class="banner-section" v-loading="bannerLoading">
      <el-carousel v-if="banners.length > 0" height="360px" :interval="4000" arrow="always">
        <el-carousel-item v-for="(item, index) in banners" :key="index">
          <div class="banner-item" @click="handleBannerClick(item)">
            <img v-if="item.imageUrl" :src="assetUrl(item.imageUrl)" :alt="item.title" class="banner-image" />
            <div v-else class="banner-placeholder" :style="{ backgroundColor: item.color || '#409eff' }">
              <h2>{{ item.title }}</h2>
              <p v-if="item.desc">{{ item.desc }}</p>
            </div>
          </div>
        </el-carousel-item>
      </el-carousel>
    </div>

    <!-- 待领养动物 -->
    <el-main class="main-content">
      <div class="section-header">
        <h2>待领养动物</h2>
          <el-button type="primary" plain size="small" class="vol-btn" @click="goVolunteer">我要当志愿者</el-button>
        <el-button text type="primary" @click="$router.push('/animals')">查看全部</el-button>
      </div>
      <div class="animal-grid" v-loading="loading">
        <el-empty v-if="!loading && animals.length === 0" description="暂无待领养动物" />
        <el-card
          v-for="animal in animals"
          :key="animal.id"
          class="animal-card"
          :body-style="{ padding: '0' }"
          shadow="hover"
          @click="goDetail(animal.id)"
        >
          <el-image
            :src="assetUrl(animal.coverImage || '')"
            fit="cover"
            class="animal-image"
          >
            <template #error>
              <div class="image-placeholder">
                <el-icon><Picture /></el-icon>
              </div>
            </template>
          </el-image>
          <div class="animal-info">
            <h3>{{ animal.name }}</h3>
            <p>{{ animal.species }} · {{ animal.breed || '未知' }}</p>
            <el-tag :type="animal.status === '待领养' ? 'primary' : 'success'" size="small">
              {{ animal.status }}
            </el-tag>
          </div>
        </el-card>
      </div>

      <!-- 最新资讯 -->
      <div class="section-header">
        <h2>最新资讯</h2>
        <el-button text type="primary" @click="$router.push('/news')">查看全部</el-button>
      </div>
      <div v-loading="newsLoading" class="news-list">
        <el-empty v-if="!newsLoading && newsList.length === 0" description="暂无资讯" />
        <div
          v-for="item in newsList"
          :key="item.id"
          class="news-item"
          @click="goNews(item.id)"
        >
          <el-image
            v-if="item.coverUrl"
            :src="assetUrl(item.coverUrl)"
            fit="cover"
            class="news-cover"
          >
            <template #error>
              <div class="news-image-placeholder">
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
      </div>
    </el-main>

    <!-- 底部 -->
    <el-footer>
      <p>&copy; 2026 流浪动物救助领养平台</p>
    </el-footer>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { getAnimalListApi } from '@/api/animal'
import { getNewsListApi } from '@/api/news'
import { getBannerListApi } from '@/api/banner'
import { formatDate } from '@/utils/format'
import { ElMessageBox } from 'element-plus'
import { ArrowDown, Picture } from '@element-plus/icons-vue'
import { assetUrl } from '@/utils/assetUrl'

const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const animals = ref([])
const newsLoading = ref(false)
const newsList = ref([])
const bannerLoading = ref(false)
const banners = ref([])

// 默认轮播图（API 失败或为空时回退）
const defaultBanners = [
  { title: '用爱终止流浪', desc: '给它们一个温暖的家', color: '#409eff' },
  { title: '领养代替购买', desc: '选择买不到的爱', color: '#67c23a' },
  { title: '每一个生命都值得被善待', desc: '加入我们，一起行动', color: '#e6a23c' }
]

function fetchBanners() {
  bannerLoading.value = true
  getBannerListApi('home')
    .then((res) => {
      if (res.code === 200 && res.data && res.data.length > 0) {
        banners.value = res.data
      } else {
        banners.value = defaultBanners
      }
    })
    .catch(() => {
      banners.value = defaultBanners
    })
    .finally(() => {
      bannerLoading.value = false
    })
}

function handleBannerClick(item) {
  if (item.linkUrl) {
    window.location.href = item.linkUrl
  }
}

function fetchAnimals() {
  loading.value = true
  getAnimalListApi({ page: 1, size: 8, status: '待领养' })
    .then((res) => {
      if (res.code === 200) {
        animals.value = res.data.records
      }
    })
    .catch(() => {})
    .finally(() => {
      loading.value = false
    })
}

function goDetail(id) {
  router.push(`/animals/${id}`)
}

function fetchNews() {
  newsLoading.value = true
  getNewsListApi({ page: 1, size: 4 })
    .then((res) => {
      if (res.code === 200) {
        newsList.value = res.data.records
      }
    })
    .catch(() => {})
    .finally(() => {
      newsLoading.value = false
    })
}

function goNews(id) {
  router.push(`/news/${id}`)
}

function handleLogout() {
  ElMessageBox.confirm('确定要退出登录吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    userStore.logout()
    router.push('/login')
  }).catch(() => {})
}

onMounted(() => {
  fetchBanners()
  fetchAnimals()
  fetchNews()
})
</script>

<style scoped>
.pc-header {
  background: #fff;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  z-index: 100;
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
  color: #409eff;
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
.banner-section {
  margin-top: 60px;
}
.banner-item {
  height: 100%;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  color: #fff;
  cursor: pointer;
  overflow: hidden;
}
.banner-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.banner-placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
}
.banner-placeholder h2 {
  font-size: 36px;
  margin-bottom: 12px;
}
.banner-placeholder p {
  font-size: 18px;
  opacity: 0.9;
}
.main-content {
  max-width: 1200px;
  margin: 0 auto;
}
.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  padding: 20px 0 0;
}
.section-header h2 {
  font-size: 24px;
}
.animal-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 20px;
}
.animal-card {
  cursor: pointer;
}
.animal-image {
  height: 200px;
  width: 100%;
}
.image-placeholder {
  height: 200px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f5f7fa;
  font-size: 48px;
  color: #c0c4cc;
}
.animal-info {
  padding: 12px 16px;
}
.animal-info h3 {
  font-size: 16px;
  margin-bottom: 4px;
}
.animal-info p {
  color: #909399;
  font-size: 13px;
  margin-bottom: 8px;
}
.news-list {
  margin-bottom: 20px;
}
.news-item {
  display: flex;
  gap: 16px;
  padding: 16px 0;
  border-bottom: 1px solid #ebeef5;
  cursor: pointer;
}
.news-item:last-child {
  border-bottom: none;
}
.news-cover {
  width: 160px;
  height: 100px;
  flex-shrink: 0;
  border-radius: 6px;
  overflow: hidden;
}
.news-image-placeholder {
  height: 100px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f5f7fa;
  font-size: 28px;
  color: #c0c4cc;
}
.news-info {
  flex: 1;
  min-width: 0;
}
.news-title {
  font-size: 16px;
  color: #303133;
  margin-bottom: 6px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.news-summary {
  color: #909399;
  font-size: 13px;
  margin-bottom: 10px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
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
.el-footer {
  text-align: center;
  color: #909399;
  margin-top: 40px;
  padding: 20px;
  border-top: 1px solid #ebeef5;
}

.vol-wrap { text-align: right; margin: 12px 0; }
.vol-btn { margin-left: 12px; }
</style>
