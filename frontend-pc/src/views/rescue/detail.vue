<template>
  <div class="page">
    <el-header class="pc-header">
      <div class="header-container">
        <h1 class="logo" @click="$router.push('/')">流浪动物救助领养平台</h1>
        <div class="header-menu">
          <el-button text @click="$router.push('/profile')">返回</el-button>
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

      <div v-else-if="rescue" class="detail-container">
        <div class="detail-header">
          <h1>救助详情</h1>
          <el-tag :type="statusType" size="large">{{ rescue.status || '未知' }}</el-tag>
        </div>

        <!-- 基本信息 -->
        <el-card class="detail-card" shadow="never">
          <template #header><h3>基本信息</h3></template>
          <el-descriptions :column="2" border>
            <el-descriptions-item label="发现地点">{{ rescue.location || '未知' }}</el-descriptions-item>
            <el-descriptions-item label="动物数量">{{ rescue.animalCount || 0 }}</el-descriptions-item>
            <el-descriptions-item label="上报时间">{{ formatDateTime(rescue.createTime) }}</el-descriptions-item>
            <el-descriptions-item label="当前状态">
              <el-tag :type="statusType">{{ rescue.status || '未知' }}</el-tag>
            </el-descriptions-item>
          </el-descriptions>
        </el-card>

        <!-- 详细描述 -->
        <el-card class="detail-card" shadow="never" v-if="rescue.description">
          <template #header><h3>详细描述</h3></template>
          <p class="desc-text">{{ rescue.description }}</p>
        </el-card>

        <!-- 现场图片 -->
        <el-card class="detail-card" shadow="never" v-if="imageList.length > 0">
          <template #header><h3>现场图片</h3></template>
          <div class="image-grid">
            <el-image
              v-for="(img, idx) in imageList"
              :key="idx"
              :src="img"
              fit="cover"
              class="image-item"
              :preview-src-list="imageList"
              :initial-index="idx"
            />
          </div>
        </el-card>

        <!-- 位置地图 -->
        <el-card class="detail-card" shadow="never" v-if="hasValidCoord">
          <template #header><h3>位置地图</h3></template>
          <div class="map-wrapper">
            <div v-if="mapLoading" class="map-loading">
              <el-icon class="is-loading" :size="28"><Loading /></el-icon>
              <span>地图加载中...</span>
            </div>
            <div v-else-if="mapError" class="map-error">
              <p>地图加载失败</p>
              <el-button type="primary" size="small" @click="initMap">重试</el-button>
            </div>
            <div ref="mapContainer" class="map-container"></div>
          </div>
        </el-card>
      </div>
    </el-main>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, nextTick, watch } from 'vue'
import { useRoute } from 'vue-router'
import { getRescueDetail } from '@/api/rescue'
import { Loading } from '@element-plus/icons-vue'
import { formatDateTime } from '@/utils/format'
import { assetUrl } from '@/utils/assetUrl'
import { loadAMap, createMap, isValidCoord, createMarker } from '@/utils/amap'

const route = useRoute()
const rescueId = route.params.id

const rescue = ref(null)
const loading = ref(false)
const error = ref(false)

// 地图相关
const mapContainer = ref(null)
const mapLoading = ref(false)
const mapError = ref(false)
let mapInstance = null

const hasValidCoord = computed(() => {
  if (!rescue.value) return false
  return isValidCoord(rescue.value.lng, rescue.value.lat)
})

const statusType = computed(() => {
  const status = rescue.value?.status
  const map = {
    '待处理': 'warning',
    '处理中': 'primary',
    '已完成': 'success',
    '已取消': 'info'
  }
  return map[status] || 'info'
})

const imageList = computed(() => {
  if (!rescue.value?.imageUrls && !rescue.value?.images) return []
  const urls = rescue.value.imageUrls || rescue.value.images || ''
  return urls.split(',').filter(Boolean).map(assetUrl)
})

function fetchDetail() {
  loading.value = true
  error.value = false
  getRescueDetail(rescueId)
    .then((res) => {
      if (res.code === 200) {
        rescue.value = res.data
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

async function initMap() {
  if (!hasValidCoord.value || !mapContainer.value) return
  mapLoading.value = true
  mapError.value = false
  try {
    await nextTick()
    const AMap = await loadAMap()
    const center = [Number(rescue.value.lng), Number(rescue.value.lat)]
    mapInstance = await createMap(mapContainer.value, {
      center,
      zoom: 15
    })
    const marker = createMarker(AMap, center, {
      label: {
        content: '救助位置',
        direction: 'top'
      }
    })
    marker.setMap(mapInstance)
  } catch (e) {
    console.error('地图初始化失败:', e)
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

watch(hasValidCoord, (val) => {
  if (val) {
    nextTick(() => initMap())
  }
})

onMounted(() => {
  fetchDetail()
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
  max-width: 1000px;
  margin: 20px auto;
}
.detail-container {
  min-height: 400px;
}
.detail-header {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 20px;
}
.detail-header h1 {
  margin: 0;
  font-size: 24px;
}
.detail-card {
  margin-bottom: 20px;
}
.desc-text {
  line-height: 1.8;
  color: #606266;
  margin: 0;
}
.image-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
}
.image-item {
  width: 100%;
  height: 150px;
  border-radius: 4px;
  cursor: pointer;
}
.loading-container {
  text-align: center;
  padding: 100px 0;
  color: #909399;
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
</style>
