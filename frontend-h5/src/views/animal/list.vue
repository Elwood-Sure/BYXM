<template>
  <div class="page">
    <van-nav-bar title="动物列表" left-text="返回" left-arrow @click-left="$router.back()" placeholder />
    <div class="search-bar">
      <van-search v-model="keyword" placeholder="搜索动物名称/品种" @search="onSearch" @clear="onSearch" shape="round" />
      <div class="filter-btn" @click="showFilter = true">
        <van-icon name="filter-o" size="20" />
        <span>筛选</span>
        <van-badge v-if="hasFilter" :content="filterCount" />
      </div>
    </div>
    <div class="view-switch">
      <van-radio-group v-model="viewMode" direction="horizontal" @change="onViewChange">
        <van-radio name="list">列表</van-radio>
        <van-radio name="map">地图</van-radio>
      </van-radio-group>
    </div>
    <div v-show="viewMode === 'map'" class="map-view-wrap">
      <div ref="mapRef" class="map-container"></div>
      <div v-if="mapLoading" class="map-loading"><van-loading size="20" vertical>地图加载中...</van-loading></div>
      <van-empty v-if="!mapLoading && mapError" description="地图加载失败">
        <van-button size="small" type="primary" plain @click="loadMapAnimals">重试</van-button>
      </van-empty>
      <van-empty v-if="!mapLoading && !mapError && mapMarkers === 0" description="附近暂无动物坐标" />
    </div>
    <div v-show="viewMode === 'list'">
      <van-tabs v-model:active="activeTab" @change="onTabChange" sticky>
      <van-tab title="全部">
        <animal-list-content
          :status="null"
          :keyword="keyword"
          :species="filterForm.species"
          :gender="filterForm.gender"
          :age-min="filterForm.ageMin"
          :age-max="filterForm.ageMax"
          ref="listAllRef"
        />
      </van-tab>
      <van-tab title="待领养">
        <animal-list-content
          status="待领养"
          :keyword="keyword"
          :species="filterForm.species"
          :gender="filterForm.gender"
          :age-min="filterForm.ageMin"
          :age-max="filterForm.ageMax"
          ref="listPendingRef"
        />
      </van-tab>
      <van-tab title="已领养">
        <animal-list-content
          status="已领养"
          :keyword="keyword"
          :species="filterForm.species"
          :gender="filterForm.gender"
          :age-min="filterForm.ageMin"
          :age-max="filterForm.ageMax"
          ref="listAdoptedRef"
        />
      </van-tab>
      </van-tabs>
    </div>

    <!-- 筛选弹窗 -->
    <van-popup v-model:show="showFilter" position="bottom" round :style="{ height: '70%' }">
      <div class="filter-panel">
        <div class="filter-header">
          <span class="filter-title">筛选条件</span>
          <span class="filter-reset" @click="resetFilter">重置</span>
        </div>
        <div class="filter-body">
          <!-- 物种 -->
          <div class="filter-section">
            <div class="filter-label">物种</div>
            <van-radio-group v-model="tempFilter.species" direction="horizontal">
              <van-radio name="">全部</van-radio>
              <van-radio name="猫">猫</van-radio>
              <van-radio name="狗">狗</van-radio>
              <van-radio name="其他">其他</van-radio>
            </van-radio-group>
          </div>
          <!-- 性别 -->
          <div class="filter-section">
            <div class="filter-label">性别</div>
            <van-radio-group v-model="tempFilter.gender" direction="horizontal">
              <van-radio name="">全部</van-radio>
              <van-radio name="公">公</van-radio>
              <van-radio name="母">母</van-radio>
            </van-radio-group>
          </div>
          <!-- 年龄范围 -->
          <div class="filter-section">
            <div class="filter-label">年龄范围（岁）</div>
            <div class="age-range">
              <van-field
                v-model="tempFilter.ageMin"
                type="digit"
                placeholder="最小"
                class="age-input"
              />
              <span class="age-sep">-</span>
              <van-field
                v-model="tempFilter.ageMax"
                type="digit"
                placeholder="最大"
                class="age-input"
              />
            </div>
          </div>
        </div>
        <div class="filter-footer">
          <van-button block round type="primary" @click="confirmFilter">确定</van-button>
        </div>
      </div>
    </van-popup>
    <van-back-top bottom="80" right="16" />
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import AnimalListContent from '@/views/animal/components/AnimalListContent.vue'
import { getAnimalListApi, getAnimalMapApi } from '@/api/animal'
import { loadAMap, createMap, isValidCoord } from '@/utils/amap'

const router = useRouter()
const keyword = ref('')
const activeTab = ref(0)
const listAllRef = ref(null)
const listPendingRef = ref(null)
const listAdoptedRef = ref(null)

// 筛选
const showFilter = ref(false)
const filterForm = reactive({
  species: '',
  gender: '',
  ageMin: '',
  ageMax: ''
})
const tempFilter = reactive({
  species: '',
  gender: '',
  ageMin: '',
  ageMax: ''
})

const hasFilter = computed(() => {
  return !!(filterForm.species || filterForm.gender || filterForm.ageMin || filterForm.ageMax)
})

const filterCount = computed(() => {
  let count = 0
  if (filterForm.species) count++
  if (filterForm.gender) count++
  if (filterForm.ageMin || filterForm.ageMax) count++
  return count
})

function resetFilter() {
  tempFilter.species = ''
  tempFilter.gender = ''
  tempFilter.ageMin = ''
  tempFilter.ageMax = ''
}

function confirmFilter() {
  filterForm.species = tempFilter.species
  filterForm.gender = tempFilter.gender
  filterForm.ageMin = tempFilter.ageMin
  filterForm.ageMax = tempFilter.ageMax
  showFilter.value = false
  // 由 AnimalListContent 的 watch 触发刷新，避免双触发导致列表重复
}

// 地图视图状态
const viewMode = ref('list')
const mapRef = ref(null)
const mapLoading = ref(false)
const mapError = ref(false)
const mapMarkers = ref(0)
let mapInstance = null
let markers = []

function onSearch() {
  const refs = [listAllRef, listPendingRef, listAdoptedRef]
  refs[activeTab.value]?.value?.refresh()
}

function onTabChange(index) {
  const refs = [listAllRef, listPendingRef, listAdoptedRef]
  refs[index]?.value?.refresh()
}

function onViewChange() {
  if (viewMode.value === 'map' && !mapInstance) {
    loadMapAnimals()
  }
}

async function loadMapAnimals() {
  if (!mapRef.value) return
  mapLoading.value = true
  mapError.value = false
  try {
    const params = { page: 1 }
    const res = await getAnimalMapApi(params)
    const records = res.code === 200 ? res.data?.records || [] : []
    const spots = records.filter((a) => isValidCoord(a.lng, a.lat))
    mapMarkers.value = spots.length

    const AMap = await loadAMap()
    mapInstance = await createMap(mapRef.value, {
      zoom: 8,
      center: [104.4, 31.0] // 四川（天府学院多校区）
    })
    markers = spots.map((a) => {
      const marker = new AMap.Marker({
        position: [Number(a.lng), Number(a.lat)],
        title: a.name,
        label: { content: a.name, direction: 'top', offset: new AMap.Pixel(-14, -4) }
      })
      marker.on('click', () => {
        router.push(`/animals/${a.id}`)
      })
      mapInstance.add(marker)
      return marker
    })
    if (spots.length > 0) {
      mapInstance.setFitView(markers, false, [40, 40, 40, 40])
    }
  } catch (e) {
    console.error('地图加载失败:', e)
    mapError.value = true
  } finally {
    mapLoading.value = false
  }
}

onMounted(() => {
  if (viewMode.value === 'map') {
    loadMapAnimals()
  }
})

onBeforeUnmount(() => {
  if (mapInstance) {
    mapInstance.destroy()
    mapInstance = null
    markers = []
  }
})
</script>

<style scoped>
.search-bar {
  display: flex;
  align-items: center;
  padding: 0 8px;
  gap: 8px;
}
.search-bar :deep(.van-search) {
  flex: 1;
  padding: 8px 0;
}
.filter-btn {
  display: flex;
  flex-direction: column;
  align-items: center;
  font-size: 12px;
  color: #646566;
  padding: 0 8px;
  position: relative;
  cursor: pointer;
}
.filter-btn .van-badge {
  position: absolute;
  top: -4px;
  right: 0;
}
.view-switch {
  display: flex;
  justify-content: center;
  margin: 8px 0;
}
.map-view-wrap {
  position: relative;
  height: calc(100vh - 180px);
  margin: 8px 12px;
  border-radius: 8px;
  overflow: hidden;
}
.map-container {
  width: 100%;
  height: 100%;
}
.map-loading {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: rgba(247, 248, 250, 0.9);
  z-index: 2;
}
.filter-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
}
.filter-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px;
  border-bottom: 1px solid #ebedf0;
}
.filter-title {
  font-size: 16px;
  font-weight: bold;
  color: #323233;
}
.filter-reset {
  font-size: 14px;
  color: #2f6b4f;
  cursor: pointer;
}
.filter-body {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
}
.filter-section {
  margin-bottom: 24px;
}
.filter-label {
  font-size: 14px;
  color: #323233;
  margin-bottom: 12px;
  font-weight: 500;
}
.age-range {
  display: flex;
  align-items: center;
  gap: 12px;
}
.age-input {
  flex: 1;
}
.age-sep {
  color: #969799;
  font-size: 16px;
}
.filter-footer {
  padding: 12px 16px;
  padding-bottom: calc(12px + env(safe-area-inset-bottom));
  border-top: 1px solid #ebedf0;
}

.page { background: var(--bg); min-height: 100vh; padding-bottom: 64px; }
.filter-btn { color: var(--brand); }
:deep(.van-search) { background: transparent; }
:deep(.van-tabs__wrap) {
  background: var(--card);
  border-radius: var(--radius) var(--radius) 0 0;
}
:deep(.van-tab--active) { color: var(--brand); font-weight: 700; }
:deep(.van-tabs__line) { background: var(--brand); }
:deep(.van-card) {
  background: var(--card);
  border-radius: var(--radius);
  margin: 8px 12px;
  overflow: hidden;
}
:deep(.van-card__thumb) {
  width: 110px;
  height: 110px;
  border-radius: var(--radius-sm);
  overflow: hidden;
}

</style>
