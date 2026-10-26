<template>
  <div class="page home-page">
    <el-header class="pc-header">
      <div class="header-container">
        <div class="brand" @click="$router.push('/')">
          <div class="brand-logo">🐾</div>
          <div>
            <div class="brand-title">流浪动物救助领养平台</div>
            <div class="brand-sub">领养代替购买 · 让爱回家</div>
          </div>
        </div>
        <div class="header-menu">
          <el-button text @click="$router.push('/animals')">动物列表</el-button>
          <el-button text @click="$router.push('/news')">救助资讯</el-button>
          <el-button text @click="$router.push('/rescue/report')">救助上报</el-button>
          <el-button text @click="$router.push('/volunteer')">工作台</el-button>
          <el-button text @click="$router.push('/schedule')">日程</el-button>
          <el-badge :value="unreadCount" :hidden="!unreadCount" :max="99" class="msg-badge">
            <el-button text @click="$router.push('/messages')">消息</el-button>
          </el-badge>
          <el-button v-if="!userStore.isLoggedIn" text @click="goPortal">登录</el-button>
          <el-button v-if="!userStore.isLoggedIn" type="primary" round class="header-cta" @click="goPortal">登录 / 注册</el-button>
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

    <section class="hero">
      <div class="hero-inner">
        <div class="hero-copy">
          <div class="hero-badge">天府学院 · 校园公益</div>
          <h1>给流浪毛孩子<br />一个温暖的家</h1>
          <p>浏览待领养动物、参与志愿义工、一起守护校园里的小生命。</p>
          <div class="hero-actions">
            <el-button type="primary" size="large" round class="hero-btn" @click="$router.push('/animals')">去看看宠物</el-button>
            <el-button size="large" round class="hero-ghost" @click="$router.push('/rescue/report')">我要上报救助</el-button>
          </div>
          <div class="hero-stats">
            <div class="stat"><b>{{ animals.length || '—' }}</b><span>待领养动物</span></div>
            <div class="stat"><b>3</b><span>覆盖校区</span></div>
            <div class="stat"><b>公益</b><span>零费用领养</span></div>
          </div>
        </div>
        <div class="hero-visual">
          <div class="hero-card">
            <div class="hero-card-title">今日推荐</div>
            <template v-if="animals[0]">
              <img class="hero-card-img" :src="assetUrl(animals[0].imageUrls || '')" :alt="animals[0].name" />
              <div class="hero-card-name">{{ animals[0].name }}</div>
              <div class="hero-card-meta">{{ animals[0].species }} · {{ animals[0].breed || '未知' }}</div>
            </template>
            <div v-else class="hero-card-ph">🐾</div>
          </div>
        </div>
      </div>
    </section>

    <section class="quick-wrap">
      <div class="quick-grid">
        <div class="quick-item" @click="$router.push('/animals')">
          <div class="qi-icon">🐾</div>
          <div><h3>找宠物</h3><p>筛选品种年龄，找到对的它</p></div>
        </div>
        <div class="quick-item" @click="$router.push('/rescue/report')">
          <div class="qi-icon">🚨</div>
          <div><h3>救助上报</h3><p>发现受伤走失，一键上报</p></div>
        </div>
        <div class="quick-item" @click="$router.push('/volunteer')">
          <div class="qi-icon">🤝</div>
          <div><h3>志愿工作台</h3><p>遛狗拍照，参与校园公益</p></div>
        </div>
        <div class="quick-item" @click="$router.push('/news')">
          <div class="qi-icon">📖</div>
          <div><h3>科普资讯</h3><p>养宠知识与救助故事</p></div>
        </div>
      </div>
    </section>

    <section class="banner-section" v-loading="bannerLoading">
      <el-carousel v-if="banners.length > 0" height="320px" :interval="4000" arrow="always" class="home-carousel">
        <el-carousel-item v-for="(item, index) in banners" :key="index">
          <div class="banner-item" @click="handleBannerClick(item)">
            <img v-if="item.imageUrl" :src="assetUrl(item.imageUrl)" :alt="item.title" class="banner-image" />
            <div v-else class="banner-placeholder">
              <h2>{{ item.title }}</h2>
              <p v-if="item.desc">{{ item.desc }}</p>
            </div>
            <div class="banner-mask">
              <div class="banner-title">{{ item.title }}</div>
              <div v-if="item.desc" class="banner-desc">{{ item.desc }}</div>
            </div>
          </div>
        </el-carousel-item>
      </el-carousel>
    </section>

    <el-main class="main-content">
      <div class="section-header">
        <div>
          <h2>待领养动物</h2>
          <p class="section-sub">它们正在等待一个家</p>
        </div>
        <el-button type="primary" round plain @click="$router.push('/animals')">查看全部</el-button>
      </div>
      <div class="animal-grid" v-loading="loading">
        <el-empty v-if="!loading && animals.length === 0" description="暂无待领养动物" />
        <div v-for="animal in animals" :key="animal.id" class="animal-card" @click="goDetail(animal.id)">
          <div class="animal-cover">
            <img :src="assetUrl(String(animal.imageUrls || '').split(',')[0])" :alt="animal.name" />
            <span v-if="animal.urgency && animal.urgency !== '普通'" class="urgency">{{ animal.urgency }}</span>
            <span class="status-chip" :class="{ adopted: animal.status !== '待领养' }">{{ animal.status }}</span>
          </div>
          <div class="animal-info">
            <h3>{{ animal.name }}</h3>
            <p>{{ animal.species }}<template v-if="animal.breed"> · {{ animal.breed }}</template><template v-if="animal.age"> · {{ animal.age }}</template></p>
            <div class="animal-loc">{{ shortLoc(animal.shelterLocation) }}</div>
          </div>
        </div>
      </div>

      <div class="section-header">
        <div>
          <h2>最新资讯</h2>
          <p class="section-sub">救助故事与养宠科普</p>
        </div>
        <el-button type="primary" round plain @click="$router.push('/news')">查看全部</el-button>
      </div>
      <div v-loading="newsLoading" class="news-list">
        <el-empty v-if="!newsLoading && newsList.length === 0" description="暂无资讯" />
        <div v-for="item in newsList" :key="item.id" class="news-item" @click="goNews(item.id)">
          <img v-if="item.coverUrl" :src="assetUrl(item.coverUrl)" class="news-cover" />
          <div v-else class="news-cover news-ph">📖</div>
          <div class="news-info">
            <h3 class="news-title">{{ item.title }}</h3>
            <p class="news-summary">{{ item.summary || '暂无摘要' }}</p>
            <div class="news-meta">
              <span class="news-author">{{ item.author || '平台' }}</span>
              <span class="news-date">{{ formatDate(item.createTime) }}</span>
            </div>
          </div>
        </div>
      </div>
    </el-main>

    <el-footer class="pc-footer">
      <p>© 2026 流浪动物救助领养平台 · 西南财经大学天府学院</p>
    </el-footer>
  </div>
</template>


<script setup>
function goPortal() { window.location.href = '/portal/' }

import request from '@/api/request'
import { getToken } from '@/utils/auth'
import { ElNotification } from 'element-plus'
import { ref, onMounted, onBeforeUnmount } from 'vue'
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
  { title: '用爱终止流浪', desc: '给它们一个温暖的家', color: '#2f6b4f' },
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

function shortLoc(loc) {
  if (!loc) return '天府学院校区'
  return loc.replace('西南财经大学天府学院', '').replace(/[（(].*?[)）]/g, '') || '天府学院'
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
    goPortal()
  }).catch(() => {})
}

const unreadCount = ref(0)

let unreadTimer = null
async function fetchUnread() {
  if (!getToken()) {
    unreadCount.value = 0
    return
  }
  try {
    const res = await request.get('/api/messages/unread-count')
    if (res.code === 200) {
      const n = typeof res.data === 'number' ? res.data : (res.data?.count || res.data || 0)
      if (n > unreadCount.value && unreadCount.value !== 0) {
        ElNotification({ title: '新消息', message: `您有 ${n} 条未读消息`, type: 'info' })
      }
      unreadCount.value = n
    }
  } catch (e) {}
}

onMounted(() => {
  if (userStore.isLoggedIn || getToken()) {
    userStore.fetchUserInfo?.()
  }
  fetchUnread()
  fetchBanners()
  fetchAnimals()
  fetchNews()
})
</script>

<style scoped>
.home-page { background: #f6f8f7; min-height: 100vh; }
.pc-header { background: #fff; box-shadow: 0 2px 12px rgba(0,0,0,0.06); height: 64px !important; }
.header-container { max-width: 1200px; margin: 0 auto; height: 100%; display: flex; align-items: center; justify-content: space-between; padding: 0 24px; }
.brand { display: flex; align-items: center; gap: 10px; cursor: pointer; }
.brand-logo { width: 40px; height: 40px; border-radius: 12px; background: linear-gradient(135deg, #2f6b4f, #5bb892); color: #fff; display: flex; align-items: center; justify-content: center; font-size: 20px; }
.brand-title { font-size: 17px; font-weight: 700; color: #222; line-height: 1.2; }
.brand-sub { font-size: 11px; color: #2f6b4f; }
.msg-badge { margin-right: 8px; }
.header-menu { display: flex; align-items: center; gap: 4px; }
.header-cta { margin-left: 8px; }
.user-dropdown { display: flex; align-items: center; gap: 4px; cursor: pointer; color: #2f6b4f; font-weight: 600; }
.hero { background: linear-gradient(135deg, #2f6b4f 0%, #3d8f6a 50%, #5bb892 100%); color: #fff; padding: 48px 24px 72px; }
.hero-inner { max-width: 1200px; margin: 0 auto; display: flex; gap: 40px; align-items: center; }
.hero-copy { flex: 1; }
.hero-badge { display: inline-block; background: rgba(255,255,255,0.18); padding: 6px 14px; border-radius: 999px; font-size: 13px; margin-bottom: 16px; }
.hero-copy h1 { font-size: 40px; line-height: 1.25; margin: 0 0 12px; font-weight: 800; }
.hero-copy > p { font-size: 16px; opacity: 0.92; margin-bottom: 24px; }
.hero-actions { display: flex; gap: 12px; margin-bottom: 28px; }
.hero-btn { background: #fff !important; color: #2f6b4f !important; border: none !important; font-weight: 700; }
.hero-ghost { background: transparent !important; color: #fff !important; border: 1px solid rgba(255,255,255,0.55) !important; }
.hero-stats { display: flex; gap: 32px; }
.hero-stats .stat b { display: block; font-size: 22px; }
.hero-stats .stat span { font-size: 12px; opacity: 0.85; }
.hero-visual { width: 280px; flex-shrink: 0; }
.hero-card { background: rgba(255,255,255,0.16); border: 1px solid rgba(255,255,255,0.25); border-radius: 18px; padding: 14px; }
.hero-card-title { font-size: 13px; margin-bottom: 8px; opacity: 0.9; }
.hero-card-img { width: 100%; height: 160px; object-fit: cover; border-radius: 12px; display: block; }
.hero-card-ph { height: 160px; border-radius: 12px; background: rgba(255,255,255,0.15); display: flex; align-items: center; justify-content: center; font-size: 48px; }
.hero-card-name { margin-top: 10px; font-size: 18px; font-weight: 700; }
.hero-card-meta { font-size: 12px; opacity: 0.85; }
.quick-wrap { max-width: 1200px; margin: -36px auto 0; padding: 0 24px; position: relative; z-index: 2; }
.quick-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px; background: #fff; border-radius: 18px; padding: 20px; box-shadow: 0 12px 32px rgba(47,107,79,0.1); }
.quick-item { display: flex; gap: 12px; align-items: center; padding: 12px; border-radius: 12px; cursor: pointer; }
.quick-item:hover { background: #f0f7f3; }
.qi-icon { width: 46px; height: 46px; border-radius: 14px; background: #e5f5ec; display: flex; align-items: center; justify-content: center; font-size: 22px; }
.quick-item h3 { margin: 0; font-size: 15px; color: #222; }
.quick-item p { margin: 2px 0 0; font-size: 12px; color: #888; }
.banner-section { max-width: 1200px; margin: 28px auto 0; padding: 0 24px; }
.home-carousel { border-radius: 16px; overflow: hidden; }
.banner-item { position: relative; height: 320px; }
.banner-image { width: 100%; height: 320px; object-fit: cover; display: block; }
.banner-placeholder { height: 320px; background: linear-gradient(135deg, #2f6b4f, #5bb892); color: #fff; display: flex; flex-direction: column; align-items: center; justify-content: center; }
.banner-mask { position: absolute; left: 0; right: 0; bottom: 0; padding: 18px 24px; background: linear-gradient(transparent, rgba(0,0,0,0.6)); color: #fff; }
.banner-title { font-size: 22px; font-weight: 700; }
.banner-desc { font-size: 13px; opacity: 0.9; }
.main-content { max-width: 1200px; margin: 0 auto; padding: 28px 24px; width: 100%; box-sizing: border-box; }
.section-header { display: flex; justify-content: space-between; align-items: center; margin: 8px 0 18px; }
.section-header h2 { margin: 0; font-size: 24px; color: #222; }
.section-sub { margin: 4px 0 0; color: #888; font-size: 13px; }
.animal-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 18px; }
.animal-card { background: #fff; border-radius: 16px; overflow: hidden; cursor: pointer; box-shadow: 0 6px 18px rgba(0,0,0,0.05); transition: transform 0.15s, box-shadow 0.15s; }
.animal-card:hover { transform: translateY(-4px); box-shadow: 0 12px 28px rgba(47,107,79,0.12); }
.animal-cover { position: relative; height: 180px; background: #eef2f0; }
.animal-cover img { width: 100%; height: 180px; object-fit: cover; display: block; }
.urgency { position: absolute; left: 10px; top: 10px; background: #f56c6c; color: #fff; font-size: 12px; padding: 2px 10px; border-radius: 999px; }
.status-chip { position: absolute; right: 10px; top: 10px; background: rgba(47,107,79,0.92); color: #fff; font-size: 12px; padding: 2px 10px; border-radius: 999px; }
.status-chip.adopted { background: rgba(120,120,120,0.9); }
.animal-info { padding: 14px 16px 16px; }
.animal-info h3 { margin: 0; font-size: 17px; color: #222; }
.animal-info p { margin: 6px 0 0; font-size: 13px; color: #666; }
.animal-loc { margin-top: 8px; font-size: 12px; color: #2f6b4f; }
.news-list { display: flex; flex-direction: column; gap: 14px; }
.news-item { display: flex; gap: 16px; background: #fff; border-radius: 14px; padding: 14px; cursor: pointer; }
.news-item:hover { box-shadow: 0 8px 20px rgba(47,107,79,0.1); }
.news-cover { width: 140px; height: 90px; object-fit: cover; border-radius: 10px; flex-shrink: 0; }
.news-ph { background: #e5f5ec; display: flex; align-items: center; justify-content: center; font-size: 28px; }
.news-title { margin: 0; font-size: 16px; color: #222; }
.news-summary { margin: 8px 0; color: #666; font-size: 13px; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.news-meta { display: flex; gap: 12px; font-size: 12px; color: #999; }
.news-author { color: #2f6b4f; }
.pc-footer { text-align: center; color: #999; background: #fff; height: 60px !important; line-height: 60px; }
@media (max-width: 960px) {
  .quick-grid, .animal-grid { grid-template-columns: 1fr 1fr; }
  .hero-visual { display: none; }
}
</style>
