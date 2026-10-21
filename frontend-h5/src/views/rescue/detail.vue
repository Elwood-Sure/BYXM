<template>
  <div class="page">
    <van-nav-bar title="救助详情" left-text="返回" left-arrow @click-left="$router.back()" placeholder />

    <div v-if="loading" class="status-container">
      <van-loading type="spinner" size="32" />
      <p>加载中...</p>
    </div>

    <div v-else-if="error" class="status-container">
      <van-empty description="加载失败，请稍后重试">
        <van-button type="primary" size="small" @click="fetchDetail">重试</van-button>
      </van-empty>
    </div>

    <div v-else-if="detail" class="detail-container">
      <!-- 状态卡片 -->
      <div class="status-card">
        <van-tag :type="statusTagType(detail.status)" size="medium">{{ detail.status }}</van-tag>
      </div>

      <!-- 图片轮播 -->
      <van-swipe v-if="imageList.length > 0" :autoplay="0" indicator-color="#2f6b4f" class="detail-swipe">
        <van-swipe-item v-for="(img, idx) in imageList" :key="idx">
          <van-image :src="img" width="100%" height="240" fit="cover" />
        </van-swipe-item>
      </van-swipe>

      <!-- 基本信息 -->
      <van-cell-group inset class="detail-group">
        <van-cell title="地点" :value="detail.location || '-'" />
        <van-cell title="动物数量" :value="detail.animalCount || 0" />
        <van-cell title="处理人" :value="detail.handler || '-'" />
        <van-cell title="处理时间" :value="detail.handleTime ? formatDateTime(detail.handleTime) : '-'" />
        <van-cell title="提交时间" :value="formatDateTime(detail.createTime)" />
      </van-cell-group>

      <!-- 地图位置 -->
      <div class="detail-section" v-if="hasCoord">
        <h4>位置地图</h4>
        <div class="detail-map" ref="mapRef"></div>
        <div v-if="mapLoading" class="detail-map-loading">
          <van-loading size="16" vertical>地图加载中...</van-loading>
        </div>
      </div>

      <!-- 描述 -->
      <div class="detail-section" v-if="detail.description">
        <h4>详细描述</h4>
        <p class="desc-text">{{ detail.description }}</p>
      </div>

      <!-- 跟进记录 -->
      <div class="detail-section" v-if="detail.followUpRecords && detail.followUpRecords.length > 0">
        <h4>跟进记录</h4>
        <van-cell-group inset>
          <van-cell
            v-for="(record, idx) in detail.followUpRecords"
            :key="idx"
            :title="record.content"
            :label="formatDateTime(record.createTime)"
          />
        </van-cell-group>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useRoute } from 'vue-router'
import { getRescueDetail } from '@/api/rescue'
import { formatDateTime } from '@/utils/format'
import { loadAMap, createMap, isValidCoord } from '@/utils/amap'
import { assetUrl } from '@/utils/assetUrl'

const route = useRoute()
const id = route.params.id

const detail = ref(null)
const loading = ref(false)
const error = ref(false)

// 地图相关
const mapRef = ref(null)
const mapLoading = ref(false)
let mapInstance = null

const hasCoord = computed(() => {
  const d = detail.value
  return !!(d && isValidCoord(d.lng, d.lat))
})

const imageList = computed(() => {
  if (!detail.value?.images) return []
  if (Array.isArray(detail.value.images)) {
    return detail.value.images.filter(Boolean).map(assetUrl)
  }
  if (typeof detail.value.images === 'string') {
    return detail.value.images.split(',').filter(Boolean).map(assetUrl)
  }
  return []
})

function statusTagType(status) {
  if (status === '已救助' || status === '已结案') return 'success'
  if (status === '无法处理') return 'danger'
  if (status === '处理中') return 'warning'
  return 'primary'
}

async function fetchDetail() {
  loading.value = true
  error.value = false
  try {
    const res = await getRescueDetail(id)
    if (res.code === 200) {
      detail.value = res.data
      if (hasCoord.value) {
        nextTick(() => initPositionMap())
      }
    }
  } catch {
    error.value = true
  } finally {
    loading.value = false
  }
}

async function initPositionMap() {
  if (!mapRef.value || mapInstance) return
  const d = detail.value
  if (!d) return
  mapLoading.value = true
  try {
    const AMap = await loadAMap()
    mapInstance = await createMap(mapRef.value, {
      zoom: 14,
      center: [Number(d.lng), Number(d.lat)]
    })
    const marker = new AMap.Marker({
      position: [Number(d.lng), Number(d.lat)],
      label: { content: d.location || '救助地点', direction: 'top', offset: new AMap.Pixel(-14, -4) }
    })
    mapInstance.add(marker)
  } catch (e) {
    console.error('救助详情地图加载失败:', e)
  } finally {
    mapLoading.value = false
  }
}

onMounted(fetchDetail)

onBeforeUnmount(() => {
  if (mapInstance) {
    mapInstance.destroy()
    mapInstance = null
  }
})
</script>

<style scoped>
.status-container {
  padding: 60px 0;
  text-align: center;
}
.status-container p {
  color: #969799;
  margin-top: 8px;
}
.detail-container {
  padding-bottom: 24px;
}
.status-card {
  display: flex;
  justify-content: center;
  padding: 20px 16px;
}
.detail-swipe {
  height: 240px;
}
.detail-group {
  margin-top: 12px;
}
.detail-section {
  margin-top: 16px;
  padding: 0 16px;
}
.detail-section h4 {
  font-size: 16px;
  margin: 0 0 8px;
}
.desc-text {
  color: #666;
  line-height: 1.6;
  font-size: 14px;
  margin: 0;
  padding: 12px;
  background: #f7f8fa;
  border-radius: 8px;
}
.detail-map {
  height: 200px;
  border-radius: 8px;
  overflow: hidden;
  position: relative;
  background-color: #f7f8fa;
}
.detail-map-loading {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(247, 248, 250, 0.85);
  z-index: 1;
}
</style>
