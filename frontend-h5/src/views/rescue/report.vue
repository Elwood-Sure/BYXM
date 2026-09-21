<template>
  <div class="page">
    <van-nav-bar title="救助上报" left-text="返回" left-arrow @click-left="$router.back()" placeholder />
    <div class="form-container">
      <h3 class="form-title">上报流浪动物救助信息</h3>
      <van-form @submit="handleSubmit">
        <van-cell-group inset>
          <van-field
            v-model="form.location"
            name="location"
            label="发现地点"
            placeholder="请输入发现位置"
            :rules="[{ required: true, message: '请输入发现地点' }]"
          >
            <template #button>
              <van-button size="small" type="primary" plain @click="locate">定位</van-button>
            </template>
          </van-field>
          <!-- 高德地图选点：点击地图设定救助点位置 -->
          <van-cell title="地图选点" label="点击地图标记救助位置" />
          <div class="map-picker" ref="mapRef">
            <div v-if="mapLoading" class="map-loading">
              <van-loading size="20" vertical>地图加载中...</van-loading>
            </div>
          </div>
          <div v-if="mapError" class="map-error">
            <van-button size="small" type="primary" plain @click="initMap">地图加载失败，点击重试</van-button>
          </div>
          <van-field
            v-model="form.animalCount"
            name="animalCount"
            type="digit"
            label="动物数量"
            placeholder="请输入数量"
            :rules="[{ required: true, message: '请输入动物数量' }]"
          />
          <van-field
            v-model="form.description"
            rows="3"
            autosize
            type="textarea"
            name="description"
            label="详细描述"
            placeholder="请描述动物的状况、周围环境等..."
            :rules="[{ required: true, message: '请填写描述信息' }]"
          />
          <van-field name="images" label="现场图片">
            <template #input>
              <van-uploader v-model="imageList" multiple :max-count="6" :after-read="afterRead" />
            </template>
          </van-field>
        </van-cell-group>
        <div style="margin: 16px;">
          <van-button round block type="primary" native-type="submit" :loading="loading">
            提交上报
          </van-button>
        </div>
      </van-form>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { showToast, showSuccessToast } from 'vant'
import request from '@/api/request'
import { loadAMap, createMap, reverseGeocode, isValidCoord } from '@/utils/amap'

const router = useRouter()
const loading = ref(false)

const form = reactive({
  location: '',
  animalCount: '',
  description: '',
  lng: null,
  lat: null
})

// 高德地图选点相关
const mapRef = ref(null)
const mapLoading = ref(false)
const mapError = ref(false)
let mapInstance = null
let markerInstance = null

// van-uploader 文件列表（含已上传 URL 与状态标记）
const imageList = ref([])

// 上传中的标记，防止图片未传完就提交
let uploadingCount = 0

function afterRead(file) {
  uploadingCount++
  uploadImage(file.file)
    .then((url) => {
      file.url = url
      file.isImage = true
    })
    .catch(() => {
      showToast('图片上传失败，请重试')
      const idx = imageList.value.indexOf(file)
      if (idx > -1) imageList.value.splice(idx, 1)
    })
    .finally(() => {
      uploadingCount--
    })
}

function uploadImage(file) {
  const fd = new FormData()
  fd.append('file', file)
  return request
    .post('/api/user/upload', fd)
    .then((res) => {
      if (res.code !== 200) throw new Error(res.message)
      return res.data
    })
}

// 初始化高德地图（容器渲染后调用）
async function initMap() {
  if (!mapRef.value || mapInstance) return
  mapLoading.value = true
  mapError.value = false
  try {
    const AMap = await loadAMap()
    mapInstance = await createMap(mapRef.value, {
      zoom: 12,
      center: [116.397428, 39.90923] // 默认北京中心，用户可自行拖拽
    })
    // 点击地图选点：放置标记 + 逆地理编码回填地址
    mapInstance.on('click', async (e) => {
      const { lng, lat } = e.lnglat
      setPickedPosition(lng, lat)
    })
    // 浏览器定位到当前位置（地图中心跟随，失败不阻塞）
    if (navigator.geolocation) {
      navigator.geolocation.getCurrentPosition(
        (pos) => {
          const { latitude, longitude } = pos.coords
          if (mapInstance) {
            mapInstance.setCenter([longitude, latitude])
          }
        },
        () => { /* 定位失败不阻塞地图 */ },
        { enableHighAccuracy: false, timeout: 8000 }
      )
    }
  } catch (e) {
    console.error('地图初始化失败:', e)
    mapError.value = true
  } finally {
    mapLoading.value = false
  }
}

// 标记选点位置并回填表单
async function setPickedPosition(lng, lat) {
  form.lng = Number(Number(lng).toFixed(6))
  form.lat = Number(Number(lat).toFixed(6))
  // 逆地理编码回填地址描述（失败则用经纬度文本）
  const address = await reverseGeocode(lng, lat)
  if (address) {
    form.location = address
  } else {
    form.location = `${form.lat}, ${form.lng}`
  }
  if (mapInstance && markerInstance) {
    markerInstance.setPosition([lng, lat])
  } else if (mapInstance) {
    const AMap = await loadAMap()
    markerInstance = new AMap.Marker({ position: [lng, lat] })
    mapInstance.add(markerInstance)
  }
}

function locate() {
  if (!navigator.geolocation) {
    showToast('当前浏览器不支持定位')
    return
  }
  loading.value = true
  navigator.geolocation.getCurrentPosition(
    async (pos) => {
      const { latitude, longitude } = pos.coords
      await setPickedPosition(longitude, latitude)
      loading.value = false
    },
    () => {
      loading.value = false
      showToast('定位失败，请手动选择地图位置')
    },
    { enableHighAccuracy: false, timeout: 8000 }
  )
}

async function handleSubmit() {
  if (uploadingCount > 0) {
    showToast('图片上传中，请稍候')
    return
  }
  loading.value = true
  // 只收集已上传成功的图片 URL（file.url 由 afterRead 写入）
  const images = imageList.value
    .filter((f) => f && f.url)
    .map((f) => f.url)
    .join(',')
  try {
    const payload = {
      ...form,
      animalCount: Number(form.animalCount),
      images,
      lng: form.lng,
      lat: form.lat
    }
    const res = await request.post('/api/rescue/report', payload)
    if (res.code === 200) {
      showSuccessToast('救助信息已上报')
      router.push('/profile')
    }
  } catch (error) {
    console.error('上报失败:', error)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  initMap()
})

onBeforeUnmount(() => {
  if (mapInstance) {
    mapInstance.destroy()
    mapInstance = null
    markerInstance = null
  }
})
</script>

<style scoped>
.form-container {
  padding: 20px 0;
}
.form-title {
  text-align: center;
  font-size: 20px;
  margin-bottom: 20px;
  color: #323233;
}
.map-picker {
  height: 240px;
  margin: 0 16px;
  border-radius: 8px;
  overflow: hidden;
  position: relative;
  background-color: #f7f8fa;
}
.map-loading,
.map-error {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1;
  background-color: #f7f8fa;
}
</style>
