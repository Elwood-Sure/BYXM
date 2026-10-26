<template>
  <div class="page">
    <van-nav-bar title="动物详情" left-text="返回" left-arrow @click-left="$router.back()" placeholder>
    </van-nav-bar>
    <div v-if="loading" class="loading-container">
      <van-loading type="spinner" size="32" />
      <p>加载中...</p>
    </div>
    <div v-else-if="error" class="error-container">
      <van-empty description="加载失败，请稍后重试">
        <van-button type="primary" size="small" @click="fetchDetail">重试</van-button>
      </van-empty>
    </div>
    <div v-else-if="animal" class="detail-container">
      <!-- 图片轮播 -->
      <van-swipe v-if="imageList.length > 0" :autoplay="0" indicator-color="#2f6b4f" class="detail-swipe">
        <van-swipe-item v-for="(img, idx) in imageList" :key="idx" @click="onPreview(idx)">
          <van-image :src="img" width="100%" height="300" fit="cover" :lazy-load="idx > 0" />
        </van-swipe-item>
      </van-swipe>
      <van-image v-else src="" width="100%" height="300" fit="cover" class="detail-placeholder">
        <template #error>暂无图片</template>
      </van-image>

      <!-- 基本信息 -->
      <div class="detail-section">
        <h3 class="animal-name">{{ animal.name }}</h3>
        <van-cell-group inset>
          <van-cell title="种类" :value="animal.species || '未知'" />
          <van-cell title="品种" :value="animal.breed || '未知'" />
          <van-cell title="年龄" :value="animal.age || '未知'" />
          <van-cell title="性别" :value="animal.gender || '未知'" />
          <van-cell title="体型" :value="animal.size || '未知'" />
          <van-cell title="健康状况" :value="animal.healthStatus || '未知'" />
          <van-cell title="疫苗" :value="animal.vaccinated === '是' ? '已完成' : '未完成'" />
          <van-cell title="绝育" :value="animal.sterilized === '是' ? '已完成' : '未完成'" />
          <van-cell title="所在地" :value="animal.shelterLocation || '未知'" />
    
          <van-cell v-if="distanceText" title="距我" :value="distanceText" />
          <!-- 救助站位置地图 -->
          <div v-if="hasCoord" class="map-block">
            <div class="map-block-head">
              <span>救助站位置</span>
              <div class="map-actions">
                <van-button size="mini" plain type="default" @click="recenterMap">回到救助点</van-button>
                <van-button size="mini" plain type="primary" :loading="locating" @click="calcMyDistance">
                  查看距我多远
                </van-button>
              </div>
            </div>
            <div class="map-stage">
              <div ref="mapRef" class="map-canvas"></div>
              <div v-show="!mapReady" class="mf-bg">
                <div class="mf-pin">📍</div>
                <div class="mf-label">{{ animal.shelterLocation || '救助站位置' }}</div>
              </div>
              </div>
            <img v-if="staticMapImg" class="static-map" :src="staticMapImg" alt="救助站位置" />
            <p class="map-addr"><b>地址：</b>{{ animal.shelterLocation || '未知' }}</p>
            <p v-if="!distanceText" class="map-tip">点击上方按钮可定位并计算与救助点的距离</p>
          </div>
          <div v-if="hasCoord && mapLoading" class="detail-map-loading">
            <van-loading size="16" vertical>地图加载中...</van-loading>
          </div>
          <van-cell title="状态">
            <template #default>
              <van-tag :type="animal.status === '待领养' ? 'primary' : 'success'">
                {{ animal.status }}
              </van-tag>
            </template>
          </van-cell>
        </van-cell-group>
      </div>

      <!-- 健康与检疫 -->
      <div class="detail-section" v-if="animal.healthStatus || animal.quarantineStatus">
        <h4>健康与检疫</h4>
        <van-cell-group inset>
          <van-cell title="健康状况" :value="animal.healthStatus || '未知'" />
          <van-cell title="疫苗" :value="animal.vaccinated === '是' ? '已完成' : '未完成'" />
          <van-cell title="绝育" :value="animal.sterilized === '是' ? '已完成' : '未完成'" />
          <van-cell title="驱虫" :value="animal.deworming || '未记录'" />
          <van-cell title="检疫状态">
            <template #value>
              <van-tag :type="animal.quarantineStatus === '合格' ? 'success' : (animal.quarantineStatus === '不合格' ? 'danger' : 'primary')">
                {{ animal.quarantineStatus || '未登记' }}
              </van-tag>
            </template>
          </van-cell>
          <van-cell v-if="animal.quarantineTime" title="检疫时间" :value="String(animal.quarantineTime).replace('T',' ').slice(0,16)" />
          <van-cell v-if="animal.quarantineCertNo" title="检疫证号" :value="animal.quarantineCertNo" />
          <van-cell v-if="animal.treatmentRecord" title="治疗记录" :value="animal.treatmentRecord" />
        </van-cell-group>
      </div>

      <!-- 描述 -->
      <div class="detail-section" v-if="animal.description">
        <h4>详情描述</h4>
        <p class="description-text">{{ animal.description }}</p>
      </div>

      <!-- 底部操作栏 -->
      <div class="action-footer">
        <div class="action-btn" @click="showShare = true">
          <van-icon name="share-o" size="20" />
          <span>分享</span>
        </div>
        <van-button
          v-if="animal.status === '待领养'"
          type="primary"
          round
          class="adopt-btn"
          :disabled="hasPendingApply"
          @click="goApply"
        >
          {{ hasPendingApply ? '已提交申请，请等待审核' : '申请领养' }}
        </van-button>
        <van-button
          v-else
          type="success"
          round
          class="adopt-btn"
          disabled
        >
          已被领养
        </van-button>
      </div>
    </div>

    <!-- 分享面板 -->
    <van-action-sheet
      v-model:show="showShare"
      :actions="shareActions"
      cancel-text="取消"
      @select="onShareSelect"
    />
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getAnimalDetailApi } from '@/api/animal'
import { getToken } from '@/utils/auth'
import request from '@/api/request'
import { loadAMap, isValidCoord, getBrowserPositionGCJ02, formatDistance, distanceViaAMap, drivingDistanceViaAMap, staticMapUrl, reverseGeocode } from '@/utils/amap'
import { showToast, showImagePreview } from 'vant'
import { assetUrl } from '@/utils/assetUrl'

const route = useRoute()
const router = useRouter()
const animalId = route.params.id

const animal = ref(null)
const loading = ref(false)
const error = ref(false)
const hasPendingApply = ref(false)
const showShare = ref(false)


// 地图相关
const mapRef = ref(null)
const mapReady = ref(false)
const mapLoading = ref(false)
let mapInstance = null
const hasCoord = computed(() => {
  const a = animal.value
  return !!(a && isValidCoord(a.lng, a.lat))
})

function onPreview(idx) {
  if (!imageList.value.length) return
  showImagePreview({
    images: imageList.value,
    startPosition: idx || 0,
    closeable: true
  })
}

const imageList = computed(() => {
  if (!animal.value?.imageUrls) return []
  return animal.value.imageUrls.split(',').filter(Boolean).map(assetUrl)
})

const shareActions = [
  { name: '复制链接', icon: 'link-o' },
  { name: '微信好友', icon: 'wechat' },
  { name: '朋友圈', icon: 'friends-o' },
  { name: '微博', icon: 'share-o' },
  { name: 'QQ', icon: 'service-o' }
]

function getShareUrl() {
  return window.location.href
}

function getShareTitle() {
  const a = animal.value
  if (!a) return '流浪动物救助领养平台'
  return `【${a.name}】正在等待领养 - 流浪动物救助领养平台`
}

async function copyToClipboard(text) {
  try {
    if (navigator.clipboard && navigator.clipboard.writeText) {
      await navigator.clipboard.writeText(text)
      return true
    }
    // 降级方案
    const textarea = document.createElement('textarea')
    textarea.value = text
    textarea.style.position = 'fixed'
    textarea.style.opacity = '0'
    document.body.appendChild(textarea)
    textarea.select()
    const success = document.execCommand('copy')
    document.body.removeChild(textarea)
    return success
  } catch {
    return false
  }
}

async function onShareSelect(action) {
  const url = getShareUrl()
  const title = getShareTitle()
  showShare.value = false

  // 支持系统原生分享（手机浏览器/微信内）
  if (action.name === '微信好友' && navigator.share) {
    try {
      await navigator.share({ title, url })
      return
    } catch {
      // 用户取消或不支持，继续走复制
    }
  }

  switch (action.name) {
    case '复制链接':
    case '微信好友':
    case '朋友圈': {
      const success = await copyToClipboard(url)
      if (success) {
        showToast(action.name === '复制链接' ? '链接已复制到剪贴板' : '链接已复制，请粘贴到' + action.name + '发送')
      } else {
        showToast('复制失败，请手动复制')
      }
      break
    }
    case '微博': {
      const u = encodeURIComponent(url)
      const t = encodeURIComponent(title)
      window.open(`https://service.weibo.com/share/share.php?url=${u}&title=${t}`, '_blank')
      break
    }
    case 'QQ': {
      const u = encodeURIComponent(url)
      const t = encodeURIComponent(title)
      window.open(`https://connect.qq.com/widget/shareqq/index.html?url=${u}&title=${t}`, '_blank')
      break
    }
    default:
      break
  }
}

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

async function fetchDetail() {
  loading.value = true
  error.value = false
  try {
    const res = await getAnimalDetailApi(animalId)
    if (res.code === 200) {
      animal.value = res.data
      const first = (res.data?.imageUrls || '').split(',').filter(Boolean)[0]
      if (first) {
        const link = document.createElement('link')
        link.rel = 'preload'
        link.as = 'image'
        link.href = assetUrl(first)
        document.head.appendChild(link)
      }
    }
  } catch (e) {
    error.value = true
    console.error('[detail] 加载失败', e)
  } finally {
    loading.value = false
    // 数据到位后再初始化地图，确保 v-if 已渲染
    if (hasCoord.value) {
      await nextTick()
      await initPositionMap()
    }
  }
}

function goApply() {
  if (hasPendingApply.value) {
    return
  }
  router.push(`/adoption/apply/${animalId}`)
}


const distanceText = ref('')
const myPos = ref(null)
const myAddress = ref('')
let userMarker = null
let routeLine = null
const locating = ref(false)

/**
 * 回到救助点：使用高德官方 API
 * - setZoomAndCenter(zoom, center) 一步回到中心+级别
 * - 备选 setFitView 仅适配救助点标记（若存在用户点则会缩放到两点）
 * 参考：https://lbs.amap.com/api/javascript-api-v2/guide/map/map
 */
function recenterMap() {
  const a = animal.value
  if (!a || !mapInstance) return
  const center = [Number(a.lng), Number(a.lat)]
  mapInstance.setZoomAndCenter(15, center)
}

async function calcMyDistance() {
  const a = animal.value
  if (!a || !hasCoord.value) {
    showToast('暂无坐标，无法测距')
    return
  }
  locating.value = true
  try {
    // 1. 浏览器定位并纠偏为 GCJ-02
    const me = await getBrowserPositionGCJ02()
    myPos.value = me
    const AMap = window.AMap || await loadAMap()

    // 2. 确保地图已初始化
    if (!mapInstance) {
      await initPositionMap()
    }
    if (mapInstance) {
      // 用户位置标记
      if (userMarker) {
        mapInstance.remove(userMarker)
        userMarker = null
      }
      userMarker = new AMap.Marker({
        position: [Number(me.lng), Number(me.lat)],
        title: '我的位置'
      })
      mapInstance.add(userMarker)

      // 连线：我 -> 救助点
      if (routeLine) {
        mapInstance.remove(routeLine)
        routeLine = null
      }
      routeLine = new AMap.Polyline({
        path: [
          [Number(me.lng), Number(me.lat)],
          [Number(a.lng), Number(a.lat)]
        ],
        strokeColor: '#2f6b4f',
        strokeWeight: 4,
        strokeOpacity: 0.85
      })
      mapInstance.add(routeLine)

      // 视野包含两点
      if (mapInstance.setFitView) {
        mapInstance.setFitView([userMarker], false, [40, 40, 40, 40])
      }
    }

    // 3. 逆地理编码（我的位置地址，可选）
    try {
      const addr = await reverseGeocode(me.lng, me.lat)
      if (addr) myAddress.value = addr
    } catch (_) { /* 忽略 */ }

    // 4. 官方驾车距离优先
    const driving = await drivingDistanceViaAMap(AMap, me, { lng: a.lng, lat: a.lat })
    const meters = driving != null
      ? driving
      : distanceViaAMap(AMap, me, { lng: a.lng, lat: a.lat })
    const suffix = driving != null ? '（驾车路程）' : '（直线距离）'
    distanceText.value = formatDistance(meters) + suffix
  } catch (e) {
    console.error('[amap] 测距失败:', e)
    showToast(e.message || '定位失败，请检查定位权限')
  } finally {
    locating.value = false
  }
}

// 初始化救助站位置地图
async function initPositionMap() {
  const a = animal.value
  if (!a || !hasCoord.value) return
  await nextTick()
  if (!mapRef.value) {
    console.error('[amap] mapRef 未挂载')
    return
  }
  console.info('[amap] 开始初始化救助站地图', a.lng, a.lat)
  if (mapInstance) {
    mapInstance.destroy()
    mapInstance = null
  }
  mapLoading.value = true
  mapReady.value = false
  try {
    const AMap = await loadAMap()
    const lng = Number(a.lng)
    const lat = Number(a.lat)
    mapInstance = new AMap.Map(mapRef.value, {
      zoom: 15,
      center: [lng, lat],
      viewMode: '2D',
      resizeEnable: true
    })
    mapInstance.add(new AMap.Marker({
      position: [lng, lat],
      title: a.name
    }))
    requestAnimationFrame(() => {
      if (mapInstance && mapInstance.resize) mapInstance.resize()
    })
    mapReady.value = true
    console.info('[amap] 救助站地图已就绪')
  } catch (e) {
    console.error('[amap] 详情地图加载失败:', e)
  } finally {
    mapLoading.value = false
  }
}

onMounted(() => {
  fetchDetail()
  checkPendingApply()
  if (getToken()) {
    }
})

onBeforeUnmount(() => {
  if (userMarker && mapInstance) mapInstance.remove(userMarker)
  if (routeLine && mapInstance) mapInstance.remove(routeLine)
  if (mapInstance) {
    mapInstance.destroy()
    mapInstance = null
  }
})
</script>

<style scoped>
.detail-container {
  padding-bottom: 120px;
}
.detail-swipe {
  height: 300px;
}
.detail-placeholder {
  height: 300px;
  background-color: #f7f8fa;
  display: flex;
  align-items: center;
  justify-content: center;
}
.detail-section {
  margin-top: 16px;
  padding: 0 16px;
}
.detail-section h4 {
  font-size: 16px;
  margin-bottom: 8px;
}
.animal-name {
  font-size: 22px;
  margin: 0 0 12px;
}
.description-text {
  color: #666;
  line-height: 1.6;
  font-size: 14px;
}
.action-footer {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  padding: 12px 16px;
  background: #fff;
  box-shadow: 0 -2px 8px rgba(0, 0, 0, 0.06);
  display: flex;
  align-items: center;
  gap: 12px;
  z-index: 200;
}
.action-btn {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #646566;
  font-size: 12px;
  gap: 2px;
  padding: 0 8px;
  cursor: pointer;
}
.adopt-btn {
  flex: 1;
}
.map-block {
  margin: 8px 12px 4px;
}
.map-actions {
  display: flex;
  gap: 6px;
  align-items: center;
}
.map-block-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
  font-weight: 600;
  color: var(--text);
}
.map-tip {
  font-size: 12px;
  color: var(--text-3);
  margin: 6px 0 0;
}
.static-map {
  width: 100%;
  height: 180px;
  object-fit: cover;
  border-radius: 8px;
  margin-top: 8px;
  background: #e5f5ec;
}
.map-addr {
  margin: 6px 0 0;
  font-size: 12px;
  color: #666;
  line-height: 1.6;
}

.mf-bg {
  position: absolute; inset: 0;
  background: linear-gradient(160deg, #d8ebe2, #b8d9c8);
  border-radius: 8px;
}
.mf-pin {
  position: absolute; left: 50%; top: 40%;
  transform: translate(-50%, -100%);
  font-size: 32px;
}
.mf-label {
  position: absolute; left: 50%; top: 50%;
  transform: translateX(-50%);
  background: rgba(47,107,79,0.92); color: #fff;
  padding: 4px 10px; border-radius: 999px; font-size: 12px;
  white-space: nowrap; max-width: 90%; overflow: hidden;
}

.detail-map {
  height: 200px;
  margin: 12px 16px;
  border-radius: 8px;
  overflow: hidden;
  position: relative;
  background-color: #f7f8fa;
}
.detail-map-loading {
  position: absolute;
  top: 12px;
  left: 16px;
  right: 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(247, 248, 250, 0.85);
  z-index: 1;
}
.loading-container,
.error-container {
  padding: 60px 0;
  text-align: center;
}

.page { background: var(--bg); padding-bottom: 120px; }
.detail-container { background: transparent; }
.detail-swipe { border-radius: 0 0 20px 20px; overflow: hidden; }
.detail-section, :deep(.van-cell-group) {
  background: var(--card);
  border-radius: var(--radius);
  margin: 12px;
  overflow: hidden;
  box-shadow: var(--shadow);
}
.animal-name { color: var(--text); font-size: 20px; }
.description-text { color: var(--text-2); line-height: 1.7; }
.action-footer {
  position: fixed; left: 0; right: 0; bottom: 0; z-index: 200;
  background: rgba(255,255,255,0.96);
  box-shadow: 0 -4px 16px rgba(0,0,0,0.06);
  padding: 10px 16px 18px;
  display: flex;
  gap: 12px;
  align-items: center;
}
.adopt-btn {
  flex: 1;
  background: var(--gradient-brand) !important;
  border: none !important;
  font-weight: 700;
}


.map-block {
  margin: 8px 12px 4px;
}
.map-actions {
  display: flex;
  gap: 6px;
  align-items: center;
}
.map-block-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
  font-weight: 600;
}
.map-stage {
  position: relative;
  width: 100%;
  height: 220px;
  border-radius: 8px;
  overflow: hidden;
  background: #e5f5ec;
}
.map-canvas {
  position: absolute;
  inset: 0;
  z-index: 1;
  width: 100%;
  height: 220px;
}
.mf-bg {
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
  font-size: 32px;
}
.mf-label {
  position: absolute;
  left: 50%;
  top: 52%;
  transform: translateX(-50%);
  background: rgba(47,107,79,0.92);
  color: #fff;
  padding: 4px 10px;
  border-radius: 999px;
  font-size: 12px;
  white-space: nowrap;
  max-width: 90%;
  overflow: hidden;
}
</style>

