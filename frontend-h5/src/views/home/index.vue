<template>
  <div class="page home-page">
    <div class="hero">
      <div class="hero-top">
        <div class="brand">
          <div class="brand-logo">🐾</div>
          <div>
            <div class="brand-title">流浪动物救助</div>
            <div class="brand-sub">领养代替购买 · 让爱回家</div>
          </div>
        </div>
        <van-icon name="search" size="22" color="#fff" @click="$router.push('/animals')" />
      </div>

      <div class="hero-stats">
        <div class="stat">
          <b>{{ animals.length || '—' }}</b>
          <span>待领养</span>
        </div>
        <div class="stat-divider" />
        <div class="stat">
          <b>100%</b>
          <span>公益领养</span>
        </div>
        <div class="stat-divider" />
        <div class="stat">
          <b>多校区</b>
          <span>天府学院</span>
        </div>
      </div>
    </div>

    <div class="home-content">
      <div class="quick-grid">
        <div class="quick-item" @click="$router.push('/animals')">
          <div class="qi-icon qi-green">🐾</div>
          <span>找宠物</span>
        </div>
        <div class="quick-item" @click="$router.push('/rescue/report')">
          <div class="qi-icon qi-orange">🚨</div>
          <span>救助上报</span>
        </div>
        <div class="quick-item" @click="$router.push('/schedule')">
          <van-icon name="calendar-o" size="22" color="#2f6b4f" />
          <div>
            <h3>预约日程</h3>
            <p>家访 · 接宠 · 回访提醒</p>
          </div>
        </div>
        <div class="quick-item" @click="$router.push('/messages')">
          <van-icon name="bell" size="22" color="#2f6b4f" />
          <div>
            <h3>消息通知</h3>
            <p>{{ unreadCount > 0 ? (unreadCount + ' 条未读') : '回访提醒与通知' }}</p>
          </div>
          <van-badge v-if="unreadCount > 0" :content="unreadCount > 99 ? '99+' : unreadCount" />
        </div>
        <div class="quick-item" @click="$router.push('/volunteer')">
          <div class="qi-icon qi-blue">🤝</div>
          <span>工作台</span>
        </div>
        <div class="quick-item" @click="$router.push('/news')">
          <div class="qi-icon qi-purple">📖</div>
          <span>科普资讯</span>
        </div>
      </div>

      <div class="section-card" v-if="banners.length > 0">
        <div class="section-head">
          <h3>平台动态</h3>
          <span class="more" @click="$router.push('/news')">更多 ›</span>
        </div>
        <van-swipe :autoplay="3500" lazy-render indicator-color="#2f6b4f" class="home-swipe">
          <van-swipe-item v-for="(item, index) in banners" :key="index">
            <div class="banner-item" @click="handleBannerClick(item)">
              <img v-if="item.imageUrl" :src="assetUrl(item.imageUrl)" :alt="item.title" class="banner-image" />
              <div class="banner-mask">
                <div class="banner-title">{{ item.title }}</div>
              </div>
            </div>
          </van-swipe-item>
        </van-swipe>
      </div>

      <div class="section-head">
        <h3>待领养动物</h3>
        <span class="more" @click="$router.push('/animals')">查看全部 ›</span>
      </div>

      <div v-if="loadError" class="load-error">
        <van-icon name="warning-o" color="#ee0a24" />
        <p>加载失败，请检查网络后重试</p>
        <van-button size="small" round type="primary" @click="retryLoad">重试</van-button>
      </div>

      <div class="animal-grid" v-else>
        <div
          v-for="animal in animals"
          :key="animal.id"
          class="animal-card"
          @click="goDetail(animal.id)"
        >
          <div class="animal-cover">
            <img v-if="animal.imageUrls" :src="assetUrl(animal.imageUrls)" :alt="animal.name" />
            <div v-else class="cover-ph">🐾</div>
            <span v-if="animal.urgency && animal.urgency !== '普通'" class="urgency">{{ animal.urgency }}</span>
            <span class="status-chip" :class="{ adopted: animal.status !== '待领养' }">
              {{ animal.status === '待领养' ? '待领养' : '已领养' }}
            </span>
          </div>
          <div class="animal-info">
            <div class="animal-name">{{ animal.name }}</div>
            <div class="animal-meta">
              {{ animal.species }}<template v-if="animal.breed"> · {{ animal.breed }}</template>
              <template v-if="animal.age"> · {{ animal.age }}</template>
            </div>
            <div class="animal-loc">
              <van-icon name="location-o" size="12" />
              {{ shortLoc(animal.shelterLocation) }}
            </div>
          </div>
        </div>
      </div>

      <van-skeleton v-if="loading && animals.length === 0" title :row="3" class="skeleton" />
      <div v-if="finished && animals.length > 0" class="end-tip">已经到底啦</div>
    </div>

    <van-tabbar v-model="active" route active-color="#2f6b4f">
      <van-tabbar-item icon="home-o" to="/">首页</van-tabbar-item>
      <van-tabbar-item icon="search" to="/animals">动物列表</van-tabbar-item>
      <van-tabbar-item icon="add-o" to="/rescue/report">救助上报</van-tabbar-item>
      <van-tabbar-item icon="friends-o" to="/volunteer">工作台</van-tabbar-item>
      <van-tabbar-item icon="contact" to="/profile">
        <van-badge v-if="unreadCount > 0" :content="unreadCount > 99 ? '99+' : unreadCount">
          <span>我的</span>
        </van-badge>
        <span v-else>我的</span>
      </van-tabbar-item>
    </van-tabbar>
  </div>
</template>

<script setup>
import { useMessageStore } from '@/stores/message'
import { getToken } from '@/utils/auth'
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getAnimalListApi } from '@/api/animal'
import { getBannerListApi } from '@/api/banner'
import { assetUrl } from '@/utils/assetUrl'

const router = useRouter()
const active = ref(0)
const loading = ref(false)
const finished = ref(false)
const loadError = ref(false)
const page = ref(1)
const animals = ref([])
const bannerLoading = ref(false)
const banners = ref([])

function shortLoc(loc) {
  if (!loc) return '天府学院校区'
  return loc.replace('西南财经大学天府学院', '').replace(/[（(].*?[)）]/g, '') || '天府学院'
}

function goDetail(id) {
  router.push(`/animals/${id}`)
}

function handleBannerClick(item) {
  if (item.linkUrl) {
    if (item.linkUrl.startsWith('http')) {
      window.open(item.linkUrl, '_blank')
    } else {
      router.push(item.linkUrl)
    }
  } else {
    router.push('/news')
  }
}

async function loadBanners() {
  bannerLoading.value = true
  try {
    const res = await getBannerListApi()
    if (res.code === 200) {
      banners.value = res.data || []
    }
  } catch (e) {
    console.error('加载轮播图失败:', e)
  } finally {
    bannerLoading.value = false
  }
}

async function onLoad() {
  try {
    const res = await getAnimalListApi({ page: page.value, size: 10, status: '待领养' })
    if (res.code === 200) {
      const records = res.data.records || []
      animals.value.push(...records)
      if (animals.value.length >= res.data.total || records.length === 0) {
        finished.value = true
      } else {
        page.value++
      }
    }
  } catch (e) {
    loadError.value = true
  } finally {
    loading.value = false
  }
}

function retryLoad() {
  loadError.value = false
  page.value = 1
  animals.value = []
  finished.value = false
  onLoad()
}

const messageStore = useMessageStore()
const unreadCount = computed(() => messageStore.unreadCount)

onMounted(() => {
  if (getToken()) {
    messageStore.fetchUnreadCount?.()
    messageStore.startPolling?.()
    import('@/stores/user').then((m) => m.useUserStore().fetchUserInfo?.()).catch(() => {})
  }
  loadBanners()
})
</script>

<style scoped>
.home-page {
  background: #f6f8f7;
  min-height: 100vh;
  padding-bottom: 72px;
}
.hero {
  background: linear-gradient(145deg, #2f6b4f 0%, #3d8f6a 55%, #5bb892 100%);
  padding: 16px 16px 48px;
  color: #fff;
  border-radius: 0 0 24px 24px;
}
.hero-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.brand {
  display: flex;
  gap: 10px;
  align-items: center;
}
.brand-logo {
  width: 42px;
  height: 42px;
  border-radius: 12px;
  background: rgba(255,255,255,0.18);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
}
.brand-title {
  font-size: 18px;
  font-weight: 700;
}
.brand-sub {
  font-size: 12px;
  opacity: 0.85;
}
.hero-stats {
  margin-top: 18px;
  background: rgba(255,255,255,0.12);
  border-radius: 14px;
  display: flex;
  align-items: center;
  padding: 12px 8px;
}
.stat {
  flex: 1;
  text-align: center;
}
.stat b {
  display: block;
  font-size: 16px;
}
.stat span {
  font-size: 11px;
  opacity: 0.85;
}
.stat-divider {
  width: 1px;
  height: 28px;
  background: rgba(255,255,255,0.25);
}
.home-content {
  margin-top: -28px;
  padding: 0 12px 16px;
  position: relative;
  z-index: 2;
}
.quick-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 10px;
  background: #fff;
  border-radius: 16px;
  padding: 14px 10px;
  box-shadow: 0 8px 24px rgba(47,107,79,0.08);
  margin-bottom: 14px;
}
.quick-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: #333;
}
.qi-icon {
  width: 42px;
  height: 42px;
  border-radius: 14px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
}
.qi-green { background: #e5f5ec; }
.qi-orange { background: #fff0e6; }
.qi-blue { background: #e8f1ff; }
.qi-purple { background: #f0e9ff; }
.section-card {
  background: #fff;
  border-radius: 16px;
  padding: 12px;
  margin-bottom: 16px;
  box-shadow: 0 6px 18px rgba(0,0,0,0.04);
}
.section-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}
.section-head h3 {
  margin: 0;
  font-size: 16px;
  color: #222;
}
.more {
  font-size: 12px;
  color: #2f6b4f;
}
.home-swipe {
  border-radius: 12px;
  overflow: hidden;
}
.banner-item {
  position: relative;
  height: 150px;
}
.banner-image {
  width: 100%;
  height: 150px;
  object-fit: cover;
  display: block;
}
.banner-mask {
  position: absolute;
  left: 0; right: 0; bottom: 0;
  padding: 10px 12px;
  background: linear-gradient(transparent, rgba(0,0,0,0.55));
}
.banner-title {
  color: #fff;
  font-size: 14px;
  font-weight: 600;
}
.animal-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}
.animal-card {
  background: #fff;
  border-radius: 16px;
  overflow: hidden;
  box-shadow: 0 4px 14px rgba(0,0,0,0.05);
}
.animal-cover {
  position: relative;
  height: 140px;
  background: #eef2f0;
}
.animal-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}
.cover-ph {
  height: 140px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 36px;
}
.urgency {
  position: absolute;
  left: 8px;
  top: 8px;
  background: #f56c6c;
  color: #fff;
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 999px;
}
.status-chip {
  position: absolute;
  right: 8px;
  top: 8px;
  background: rgba(47,107,79,0.92);
  color: #fff;
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 999px;
}
.status-chip.adopted {
  background: rgba(120,120,120,0.9);
}
.animal-info {
  padding: 10px 12px 12px;
}
.animal-name {
  font-size: 15px;
  font-weight: 700;
  color: #222;
}
.animal-meta {
  margin-top: 4px;
  font-size: 12px;
  color: #666;
}
.animal-loc {
  margin-top: 6px;
  font-size: 11px;
  color: #2f6b4f;
  display: flex;
  align-items: center;
  gap: 2px;
}
.skeleton {
  margin-top: 12px;
}
.end-tip {
  text-align: center;
  color: #999;
  font-size: 12px;
  padding: 16px 0 8px;
}
.load-error {
  text-align: center;
  padding: 32px 0;
  color: #666;
}
</style>
