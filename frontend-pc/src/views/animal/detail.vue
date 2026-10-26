<template>
  <div class="page">
    <el-header class="pc-header">
      <div class="header-container">
        <h1 class="logo" @click="$router.push('/')">流浪动物救助领养平台</h1>
        <div class="header-menu">
          <el-button text @click="$router.push('/animals')">返回列表</el-button>
        </div>
      </div>
    </el-header>

    <el-main class="main-content">
      <div v-if="loading" class="loading-container">
        <el-icon class="is-loading" :size="32"><Loading /></el-icon>
        <p>加载中...</p>
      </div>

      <el-result v-else-if="error" status="error" title="加载失败" sub-title="请稍后重试">
        <template #extra>
          <el-button type="primary" @click="fetchDetail">重试</el-button>
        </template>
      </el-result>

      <div v-else-if="animal" class="detail-container">
        <!-- 图片 -->
        <div class="detail-top">
          <div class="detail-gallery">
            <el-image
              v-if="imageList.length > 0"
              :src="imageList[0]"
              :preview-src-list="imageList"
              :initial-index="0"
              fit="cover"
              :preview-teleported="true"
              :lazy="false"
              class="detail-main-image"
            >
              <template #error>
                <div class="image-placeholder">
                  <el-icon :size="48"><Picture /></el-icon>
                </div>
              </template>
            </el-image>
            <div v-else class="image-placeholder">
              <el-icon :size="48"><Picture /></el-icon>
            </div>
            <div class="thumb-list" v-if="imageList.length > 1">
              <el-image
                v-for="(img, idx) in imageList"
                :preview-src-list="imageList"
                :initial-index="idx"
                :preview-teleported="true"
                :key="idx"
                :src="img"
                fit="cover"
                lazy
                class="thumb-item"
              />
            </div>
          </div>

          <div class="detail-header-info">
            <div class="title-row">
              <h1>{{ animal.name }}</h1>
              <div class="title-actions">
                <el-button
                  class="action-btn"
                  :icon="Share"
                  @click.stop="handleShare"
                >
                  分享
                </el-button>
              </div>
            </div>
            <el-tag :type="animal.status === '待领养' ? 'primary' : 'success'" size="large">
              {{ animal.status }}
            </el-tag>
            <el-descriptions class="quick-info" :column="2" border>
              <el-descriptions-item label="种类">{{ animal.species || '未知' }}</el-descriptions-item>
              <el-descriptions-item label="品种">{{ animal.breed || '未知' }}</el-descriptions-item>
              <el-descriptions-item label="年龄">{{ animal.age || '未知' }}</el-descriptions-item>
              <el-descriptions-item label="性别">{{ animal.gender || '未知' }}</el-descriptions-item>
              <el-descriptions-item label="体型">{{ animal.size || '未知' }}</el-descriptions-item>
              <el-descriptions-item label="所在地">{{ animal.shelterLocation || '未知' }}</el-descriptions-item>
            </el-descriptions>
          </div>
        </div>

        <!-- 详情信息 -->
        <el-card class="detail-card" shadow="never">
          <template #header><h3>健康与检疫</h3></template>
          <el-descriptions :column="2" border>
            <el-descriptions-item label="健康状况">{{ animal.healthStatus || '未知' }}</el-descriptions-item>
            <el-descriptions-item label="疫苗">{{ animal.vaccinated === '是' ? '已完成' : '未完成' }}</el-descriptions-item>
            <el-descriptions-item label="绝育">{{ animal.sterilized === '是' ? '已完成' : '未完成' }}</el-descriptions-item>
            <el-descriptions-item label="驱虫">{{ animal.deworming || '未记录' }}</el-descriptions-item>
            <el-descriptions-item label="检疫状态">
              <el-tag :type="animal.quarantineStatus === '合格' ? 'success' : (animal.quarantineStatus === '不合格' ? 'danger' : 'primary')">
                {{ animal.quarantineStatus || '未登记' }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="检疫证号">{{ animal.quarantineCertNo || '—' }}</el-descriptions-item>
            <el-descriptions-item label="治疗记录" :span="2">{{ animal.treatmentRecord || '—' }}</el-descriptions-item>
          </el-descriptions>
        </el-card>

        <el-card class="detail-card" shadow="never">
          <template #header><h3>详细信息</h3></template>
          <el-descriptions :column="2" border>
            <el-descriptions-item label="健康状况">{{ animal.healthStatus || '未知' }}</el-descriptions-item>
            <el-descriptions-item label="疫苗">
              <el-tag :type="animal.vaccinated === '是' ? 'success' : 'info'">
                {{ animal.vaccinated === '是' ? '已完成' : '未完成' }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="绝育">
              <el-tag :type="animal.sterilized === '是' ? 'success' : 'info'">
                {{ animal.sterilized === '是' ? '已完成' : '未完成' }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="所在地">{{ animal.shelterLocation || '未知' }}</el-descriptions-item>
          </el-descriptions>
        </el-card>

        <el-card class="detail-card" shadow="never" v-if="animal.description">
          <template #header><h3>详情描述</h3></template>
          <p class="desc-text">{{ animal.description }}</p>
        </el-card>

        <!-- 位置地图 -->
        <el-card class="detail-card" shadow="never" v-if="hasValidCoord">
          <template #header>
            <h3>救助站位置</h3>
          </template>
          <div class="map-stage">
            <!-- 高德真实地图 -->
            <div ref="mapContainer" class="map-container" />
            <!-- 兜底示意（地图 ready 后隐藏） -->
            <div v-show="!mapReady" class="map-fallback">
              <div class="mf-pin">📍</div>
              <div class="mf-label">{{ animal.shelterLocation || '救助站' }}</div>
            </div>
          </div>
          <div class="map-addr">
            <b>救助站地址：</b>{{ animal.shelterLocation || '未知' }}
          </div>
        </el-card>


        <div class="adopt-bar" v-if="animal.status === '待领养'">
          <el-button type="primary" size="large" :disabled="hasPendingApply" @click="goApply">
            {{ hasPendingApply ? '已提交申请，请等待审核' : '申请领养' }}
          </el-button>
        </div>
      </div>
    </el-main>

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
import { ref, computed, onMounted, onBeforeUnmount, nextTick, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getAnimalDetailApi } from '@/api/animal'
import { getToken } from '@/utils/auth'
import { ElMessage } from 'element-plus'
import request from '@/api/request'
import { Loading, Picture, Share } from '@element-plus/icons-vue'
import ShareDialog from '@/components/ShareDialog.vue'
import { assetUrl } from '@/utils/assetUrl'
import { loadAMap, createMap, isValidCoord, createMarker } from '@/utils/amap'

const route = useRoute()
const router = useRouter()
const animalId = route.params.id

const animal = ref(null)
const loading = ref(false)
const error = ref(false)
const hasPendingApply = ref(false)

// 分享
const shareVisible = ref(false)
const shareUrl = ref('')
const shareTitle = ref('')
const shareDesc = ref('')

function handleShare() {
  if (!animal.value) return
  shareUrl.value = window.location.href
  shareTitle.value = `【${animal.value.name}】正在等待领养`
  shareDesc.value = [
    animal.value.species,
    animal.value.breed,
    animal.value.age,
    animal.value.gender
  ].filter(Boolean).join(' · ') + ' — 流浪动物救助领养平台'
  shareVisible.value = true
}

// 地图相关
const mapContainer = ref(null)
const mapLoading = ref(false)
const mapError = ref(false)
const mapReady = ref(false)
let mapInstance = null

const hasValidCoord = computed(() => {
  if (!animal.value) return false
  return isValidCoord(animal.value.lng, animal.value.lat)
})

const imageList = computed(() => {
  if (!animal.value?.imageUrls) return []
  return animal.value.imageUrls.split(',').filter(Boolean).map(assetUrl)
})

async function checkPendingApply() {
  // 仅对已登录用户校验是否已提交待审核申请
  if (!getToken()) return
  try {
    const res = await request.get('/api/adoption/my', { params: { page: 1, size: 100 } })
    if (res.code === 200 && res.data?.records) {
      hasPendingApply.value = res.data.records.some(
        (a) => Number(a.animalId) === Number(animalId) && a.status === '待审核'
      )
    }
  } catch {
    // 查询失败不影响详情展示，静默忽略
  }
}

function fetchDetail() {
  loading.value = true
  error.value = false
  getAnimalDetailApi(animalId)
    .then((res) => {
      if (res.code === 200) {
        animal.value = res.data
        // 提前预加载首图，降低 LCP
        const first = (res.data?.imageUrls || '').split(',').filter(Boolean)[0]
        if (first) {
          const link = document.createElement('link')
          link.rel = 'preload'
          link.as = 'image'
          link.href = assetUrl(first)
          document.head.appendChild(link)
        }
      }
    })
    .catch(() => {
      error.value = true
    })
    .finally(() => {
      loading.value = false
    })
}

function goApply() {
  if (hasPendingApply.value) {
    return
  }
  router.push(`/adoption/apply/${animalId}`)
}

async function initMap() {
  if (!hasValidCoord.value) return
  if (!mapContainer.value) {
    console.warn('[amap] map container not ready')
    return
  }
  mapLoading.value = true
  mapError.value = false
  mapReady.value = false
  try {
    const AMap = await loadAMap()
    const lng = Number(animal.value.lng)
    const lat = Number(animal.value.lat)
    if (mapInstance) {
      mapInstance.destroy()
      mapInstance = null
    }
    mapInstance = new AMap.Map(mapContainer.value, {
      zoom: 15,
      center: [lng, lat],
      viewMode: '2D',
      resizeEnable: true
    })
    const marker = new AMap.Marker({
      position: [lng, lat],
      title: animal.value.name || '救助站'
    })
    mapInstance.add(marker)
    // 容器就绪后强制刷新尺寸，避免空白
    requestAnimationFrame(() => {
      if (mapInstance && mapInstance.resize) mapInstance.resize()
    })
    mapReady.value = true
  } catch (e) {
    console.error('[amap] 救助站地图加载失败:', e)
    mapError.value = true
  } finally {
    mapLoading.value = false
  }
}

function destroyMap() {
  if (mapInstance) {
    mapInstance.destroy()
    mapInstance = null
  }
}

// 监听数据加载完成后初始化地图
watch(
  [hasValidCoord, () => animal.value?.id],
  async ([val]) => {
    if (val) {
      await nextTick()
      // 容器可能晚一拍挂载，重试至多 3 次
      for (let i = 0; i < 3; i++) {
        if (mapContainer.value) {
          await initMap()
          return
        }
        await new Promise((r) => setTimeout(r, 100))
      }
      await initMap()
    }
  },
  { immediate: true }
)

onMounted(() => {
  fetchDetail()
  checkPendingApply()
})

onBeforeUnmount(() => {
  destroyMap()
})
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
.main-content {
  max-width: 1200px;
  margin: 20px auto;
}
.detail-top {
  display: flex;
  gap: 30px;
  margin-bottom: 20px;
}
.detail-gallery {
  flex: 1;
  max-width: 500px;
}
.detail-main-image {
  width: 100%;
  height: 340px;
  border-radius: 8px;
}
.thumb-list {
  display: flex;
  gap: 8px;
  margin-top: 8px;
}
.thumb-item {
  width: 80px;
  height: 60px;
  border-radius: 4px;
  cursor: pointer;
}
.image-placeholder {
  width: 100%;
  height: 340px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f5f7fa;
  border-radius: 8px;
  color: #c0c4cc;
}
.detail-header-info {
  flex: 1;
}
.title-row {
  display: flex;
  align-items: center;
  gap: 12px;
}
.detail-header-info h1 {
  font-size: 28px;
  margin-bottom: 12px;
}
.quick-info {
  margin-top: 16px;
}
.detail-card {
  margin-bottom: 20px;
}
.desc-text {
  line-height: 1.8;
  color: #606266;
}
.adopt-bar {
  padding: 20px 0;
  text-align: center;
}
.loading-container {
  text-align: center;
  padding: 100px 0;
  color: #909399;
}
.map-stage {
  position: relative;
  width: 100%;
  height: 320px;
  border-radius: 10px;
  overflow: hidden;
  background: #e5f5ec;
}
.map-stage .map-container {
  width: 100%;
  height: 320px;
  position: absolute;
  inset: 0;
  z-index: 2;
}
.map-fallback {
  position: absolute;
  inset: 0;
  z-index: 1;
  background: linear-gradient(160deg, #d8ebe2, #b8d9c8);
}
.mf-pin {
  position: absolute;
  left: 50%;
  top: 42%;
  transform: translate(-50%, -100%);
  font-size: 36px;
}
.mf-label {
  position: absolute;
  left: 50%;
  top: 52%;
  transform: translateX(-50%);
  background: rgba(47,107,79,0.92);
  color: #fff;
  padding: 4px 12px;
  border-radius: 999px;
  font-size: 12px;
  white-space: nowrap;
}
.map-wrapper {
  position: relative;
  width: 100%;
}
.map-container {
  width: 100%;
  height: 300px;
  border-radius: 4px;
}
.map-loading {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background: #f5f7fa;
  color: #909399;
  gap: 8px;
  z-index: 10;
  border-radius: 4px;
}
.map-fallback {
  position: absolute;
  inset: 0;
  z-index: 0;
  pointer-events: none;
}
.mf-bg {
  width: 100%;
  height: 100%;
  background: linear-gradient(160deg, #d8ebe2 0%, #b8d9c8 45%, #e8f2ec 100%);
  border-radius: 10px;
  position: relative;
  overflow: hidden;
}
.mf-grid {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(47,107,79,0.12) 1px, transparent 1px),
    linear-gradient(90deg, rgba(47,107,79,0.12) 1px, transparent 1px);
  background-size: 36px 36px;
}
.mf-pin {
  position: absolute;
  left: 50%;
  top: 42%;
  transform: translate(-50%, -100%);
  font-size: 36px;
  filter: drop-shadow(0 4px 8px rgba(0,0,0,0.25));
}
.mf-label {
  position: absolute;
  left: 50%;
  top: 52%;
  transform: translateX(-50%);
  background: rgba(47,107,79,0.9);
  color: #fff;
  padding: 4px 12px;
  border-radius: 999px;
  font-size: 12px;
  white-space: nowrap;
}
.map-container {
  position: relative;
  z-index: 1;
}
.static-map {
  width: 100%;
  height: 300px;
  object-fit: cover;
  border-radius: 10px;
  background: #e5f5ec;
  margin-top: 8px;
}
.map-addr {
  margin-top: 10px;
  padding: 10px 12px;
  background: #f6f8f7;
  border-radius: 8px;
  font-size: 13px;
  color: #444;
  line-height: 1.6;
}
.map-error {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background: #f5f7fa;
  color: #909399;
  gap: 12px;
  z-index: 10;
  border-radius: 4px;
}
.map-error p {
  margin: 0;
}

.page { background: var(--bg); min-height: 100vh; }
:deep(.el-card) {
  border: none;
  border-radius: var(--radius);
  box-shadow: var(--shadow);
}
.detail-image { border-radius: 12px; }
.adopt-btn {
  background: var(--gradient-brand) !important;
  border: none !important;
  font-weight: 700;
}

</style>