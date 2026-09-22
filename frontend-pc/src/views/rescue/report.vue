<template>
  <div class="page">
    <el-header class="pc-header">
      <div class="header-container">
        <h1 class="logo" @click="$router.push('/')">流浪动物救助领养平台</h1>
      </div>
    </el-header>
    <el-main class="main-content">
      <el-card class="form-card" shadow="never">
        <template #header><h2>上报流浪动物救助信息</h2></template>
        <el-form :model="form" :rules="rules" ref="formRef" label-width="100px" label-position="right">
          <el-form-item label="发现地点" prop="location">
            <el-input v-model="form.location" placeholder="请输入发现位置" />
          </el-form-item>
          <el-form-item label="地图选点">
            <div class="map-picker-wrapper">
              <div class="map-picker-tip">
                <el-icon><LocationInformation /></el-icon>
                <span>点击地图选择救助位置</span>
              </div>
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
          </el-form-item>
          <el-form-item label="动物数量" prop="animalCount">
            <el-input-number v-model="form.animalCount" :min="1" :max="100" />
          </el-form-item>
          <el-form-item label="详细描述" prop="description">
            <el-input
              v-model="form.description"
              type="textarea"
              :rows="5"
              placeholder="请描述动物的状况、周围环境等..."
            />
          </el-form-item>
          <el-form-item label="现场图片">
            <el-upload
              v-model:file-list="fileList"
              :action="uploadUrl"
              :headers="uploadHeaders"
              list-type="picture-card"
              :limit="9"
              :on-preview="handlePicturePreview"
              :on-remove="handleRemove"
              :before-upload="beforeUpload"
              :on-success="handleUploadSuccess"
              :on-error="handleUploadError"
              accept="image/jpeg,image/png,image/gif,image/jpg"
            >
              <el-icon><Plus /></el-icon>
            </el-upload>
            <div class="upload-tip">支持 jpg、png、gif 格式，单张图片不超过 5MB，最多上传 9 张</div>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="loading" @click="handleSubmit" size="large">
              提交上报
            </el-button>
          </el-form-item>
        </el-form>
      </el-card>
    </el-main>

    <!-- 图片预览 -->
    <el-dialog v-model="previewVisible" title="图片预览" width="600px">
      <img :src="assetUrl(previewImage)" style="width: 100%" />
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Plus, Loading, LocationInformation } from '@element-plus/icons-vue'
import request from '@/api/request'
import { getToken } from '@/utils/auth'
import { assetUrl } from '@/utils/assetUrl'
import { loadAMap, createMap, reverseGeocode, isValidCoord, createMarker } from '@/utils/amap'

const router = useRouter()
const formRef = ref(null)
const loading = ref(false)

const form = reactive({
  location: '',
  animalCount: 1,
  description: '',
  images: '',
  lng: null,
  lat: null
})

const rules = {
  location: [{ required: true, message: '请输入发现地点', trigger: 'blur' }],
  animalCount: [{ required: true, message: '请输入动物数量', trigger: 'blur' }],
  description: [{ required: true, message: '请填写描述信息', trigger: 'blur' }]
}

// 图片上传
const fileList = ref([])
const previewVisible = ref(false)
const previewImage = ref('')

const uploadUrl = computed(() => {
  return `${import.meta.env.VITE_API_BASE_URL}/api/user/upload`
})

const uploadHeaders = computed(() => {
  const token = getToken()
  return token ? { Authorization: `Bearer ${token}` } : {}
})

function beforeUpload(file) {
  const isImage = ['image/jpeg', 'image/png', 'image/gif', 'image/jpg'].includes(file.type)
  if (!isImage) {
    ElMessage.error('只支持 jpg、png、gif 格式的图片')
    return false
  }
  const isLt5M = file.size / 1024 / 1024 < 5
  if (!isLt5M) {
    ElMessage.error('单张图片大小不能超过 5MB')
    return false
  }
  return true
}

function handleUploadSuccess(response, uploadFile) {
  if (response.code === 200) {
    uploadFile.url = response.data
    updateImages()
  } else {
    ElMessage.error(response.message || '上传失败')
    // 移除上传失败的文件
    const idx = fileList.value.indexOf(uploadFile)
    if (idx > -1) {
      fileList.value.splice(idx, 1)
    }
  }
}

function handleUploadError(error, uploadFile) {
  console.error('上传失败:', error)
  ElMessage.error('图片上传失败，请重试')
  // 移除上传失败的文件
  const idx = fileList.value.indexOf(uploadFile)
  if (idx > -1) {
    fileList.value.splice(idx, 1)
  }
}

function handleRemove(uploadFile) {
  updateImages()
}

function handlePicturePreview(uploadFile) {
  previewImage.value = uploadFile.url
  previewVisible.value = true
}

function updateImages() {
  const urls = fileList.value
    .filter((f) => f.url)
    .map((f) => f.url)
  form.images = urls.join(',')
}

// 地图相关
const mapContainer = ref(null)
const mapLoading = ref(false)
const mapError = ref(false)
let mapInstance = null
let markerInstance = null

async function initMap() {
  if (!mapContainer.value) return
  mapLoading.value = true
  mapError.value = false
  try {
    await nextTick()
    const AMap = await loadAMap()
    mapInstance = await createMap(mapContainer.value, {
      zoom: 14,
      center: [116.397428, 39.90923] // 默认北京
    })
    // 绑定点击事件
    mapInstance.on('click', handleMapClick)
    // 尝试浏览器定位
    tryLocate(AMap)
  } catch (e) {
    console.error('地图初始化失败:', e)
    mapError.value = true
  } finally {
    mapLoading.value = false
  }
}

function tryLocate(AMap) {
  if (!navigator.geolocation) return
  navigator.geolocation.getCurrentPosition(
    (position) => {
      const lng = position.coords.longitude
      const lat = position.coords.latitude
      if (isValidCoord(lng, lat) && mapInstance) {
        mapInstance.setCenter([lng, lat])
        mapInstance.setZoom(16)
      }
    },
    () => {
      // 定位失败不影响使用，静默忽略
    },
    { enableHighAccuracy: true, timeout: 5000 }
  )
}

async function handleMapClick(e) {
  if (!mapInstance) return
  const lng = e.lnglat.getLng()
  const lat = e.lnglat.getLat()
  if (!isValidCoord(lng, lat)) return

  const AMap = await loadAMap()

  // 更新或创建标记
  if (markerInstance) {
    markerInstance.setPosition([lng, lat])
  } else {
    markerInstance = createMarker(AMap, [lng, lat])
    markerInstance.setMap(mapInstance)
  }

  // 保存坐标
  form.lng = lng
  form.lat = lat

  // 逆地理编码回填地址
  try {
    const address = await reverseGeocode(lng, lat)
    if (address) {
      form.location = address
    }
  } catch (e) {
    console.error('逆地理编码失败:', e)
  }
}

function destroyMap() {
  if (markerInstance) {
    markerInstance.setMap(null)
    markerInstance = null
  }
  if (mapInstance) {
    mapInstance.off('click', handleMapClick)
    mapInstance.destroy()
    mapInstance = null
  }
}

onMounted(() => {
  initMap()
})

onBeforeUnmount(() => {
  destroyMap()
})

async function handleSubmit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    const res = await request.post('/api/rescue/report', form)
    if (res.code === 200) {
      ElMessage.success('救助信息已上报')
      router.push('/profile')
    }
  } catch (error) {
    console.error('上报失败:', error)
  } finally {
    loading.value = false
  }
}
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
  align-items: center;
  height: 100%;
}
.logo {
  font-size: 20px;
  cursor: pointer;
  color: #409eff;
}
.main-content {
  max-width: 800px;
  margin: 20px auto;
}
.upload-tip {
  font-size: 12px;
  color: #909399;
  margin-top: 8px;
}
.map-picker-wrapper {
  position: relative;
  width: 100%;
}
.map-picker-tip {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: #909399;
  margin-bottom: 8px;
}
.map-container {
  width: 100%;
  height: 400px;
  border-radius: 4px;
  border: 1px solid #dcdfe6;
}
.map-loading {
  position: absolute;
  top: 28px;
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
  border: 1px solid #dcdfe6;
}
.map-error {
  position: absolute;
  top: 28px;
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
  border: 1px solid #dcdfe6;
}
.map-error p {
  margin: 0;
}
</style>