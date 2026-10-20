<template>
  <div class="page">
    <van-nav-bar title="流浪动物救助领养平台" fixed placeholder />
    <div class="home-content">
      <van-swipe v-if="!bannerLoading && banners.length > 0" :autoplay="3000" lazy-render indicator-color="#1989fa">
        <van-swipe-item v-for="(item, index) in banners" :key="index">
          <div class="banner-item" @click="handleBannerClick(item)">
            <img v-if="item.imageUrl" :src="assetUrl(item.imageUrl)" :alt="item.title" class="banner-image" />
            <div v-else class="banner-placeholder" :style="{ backgroundColor: item.color || '#1989fa' }">
              <h3>{{ item.title }}</h3>
              <p v-if="item.desc">{{ item.desc }}</p>
            </div>
          </div>
        </van-swipe-item>
      </van-swipe>
      <van-skeleton v-else-if="bannerLoading" title :row="0" class="banner-skeleton" />
      <div class="news-entry" @click="$router.push('/news')">
        <div>
          <h3>救助资讯</h3>
          <p>了解领养知识、救助故事与平台动态</p>
        </div>
        <van-icon name="arrow" color="#969799" />
      </div>
      <div class="section-title">待领养动物</div>
      <div v-if="loadError" class="load-error">
        <van-icon name="warning-o" color="#ee0a24" />
        <p>加载失败，请检查网络后重试</p>
        <van-button size="small" type="primary" @click="retryLoad">重试</van-button>
      </div>
      <van-list
        v-if="!loadError"
        v-model:loading="loading"
        :finished="finished"
        finished-text="没有更多了"
        @load="onLoad"
      >
        <van-card
          v-for="animal in animals"
          :key="animal.id"
          :title="animal.name"
          :desc="`${animal.species} · ${animal.breed || '未知'} · ${animal.age || '未知'}龄`"
          :thumb="assetUrl(animal.coverImage || '')"
          @click="goDetail(animal.id)"
        >
          <template #tags>
            <van-tag type="primary" size="small">{{ animal.status === '待领养' ? '待领养' : '已领养' }}</van-tag>
            <div class="volunteer-entry">
    <van-button type="primary" block size="small" @click="$router.push('/volunteer')">志愿者/义工招募</van-button>
  </div>
</template>
          <template #footer>
            <van-button size="small" @click.stop="goDetail(animal.id)">查看详情</van-button>
          </template>
        </van-card>
      </van-list>
    </div>
    <van-tabbar v-model="active" route>
      <van-tabbar-item icon="home-o" to="/">首页</van-tabbar-item>
      <van-tabbar-item icon="search" to="/animals">动物列表</van-tabbar-item>
      <van-tabbar-item icon="add-o" to="/rescue/report">救助上报</van-tabbar-item>
      <van-tabbar-item icon="contact" to="/profile">我的</van-tabbar-item>
    </van-tabbar>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getAnimalListApi } from '@/api/animal'
import { getBannerListApi } from '@/api/banner'
import { assetUrl } from '@/utils/assetUrl'

const router = useRouter()
async function goVolunteer() {
  router.push('/volunteer')
}
const active = ref(0)
const loading = ref(false)
const finished = ref(false)
const loadError = ref(false)
const page = ref(1)
const animals = ref([])
const bannerLoading = ref(false)
const banners = ref([])

// 默认轮播图（API 失败或为空时回退）
const defaultBanners = [
  { title: '用爱终止流浪', desc: '给它们一个温暖的家', color: '#1989fa' },
  { title: '领养代替购买', desc: '选择买不到的爱', color: '#07c160' },
  { title: '每一个生命都值得被善待', desc: '加入我们，一起行动', color: '#ff976a' }
]

function fetchBanners() {
  bannerLoading.value = true
  getBannerListApi('h5')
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

function onLoad() {
  loading.value = true
  loadError.value = false
  getAnimalListApi({ page: page.value, size: 10 })
    .then((res) => {
      if (res.code === 200) {
        const data = res.data
        animals.value.push(...data.records)
        if (data.records.length < 10) {
          finished.value = true
        } else {
          page.value++
        }
      } else {
        loadError.value = true
        finished.value = true
      }
    })
    .catch(() => {
      loadError.value = true
      finished.value = true
    })
    .finally(() => {
      loading.value = false
    })
}

function retryLoad() {
  loadError.value = false
  finished.value = false
  page.value = 1
  animals.value = []
  onLoad()
}

function goDetail(id) {
  router.push(`/animals/${id}`)
}

onMounted(() => {
  fetchBanners()
})
</script>

<style scoped>
.home-content {
  padding-bottom: 60px;
}
.banner-item {
  height: 180px;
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
.banner-placeholder h3 {
  font-size: 20px;
  margin-bottom: 8px;
}
.banner-placeholder p {
  font-size: 14px;
  opacity: 0.9;
}
.banner-skeleton {
  padding: 0;
  height: 180px;
}
.banner-skeleton :deep(.van-skeleton__title) {
  height: 180px;
  margin: 0;
}
.news-entry {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin: 16px 16px 0;
  padding: 14px 16px;
  background: #f7f8fa;
  border-radius: 8px;
  cursor: pointer;
}
.news-entry h3 {
  font-size: 16px;
  color: #323233;
  margin-bottom: 4px;
}
.news-entry p {
  font-size: 13px;
  color: #969799;
}
.section-title {
  padding: 16px;
  font-size: 18px;
  font-weight: bold;
  color: #323233;
}


.volunteer-row {
  display: flex;
  justify-content: flex-end;
  margin: 8px 16px;
}
</style>

