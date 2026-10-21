<template>
  <div class="rescue-management">
    <h2 class="page-title">救助管理</h2>

    <el-card shadow="never" class="search-card">
      <SearchForm :form="searchForm" @search="handleSearch" @reset="handleReset">
        <el-form-item label="关键词">
          <el-input v-model="searchForm.keyword" placeholder="地点/描述/上报人" clearable style="width:200px" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="searchForm.status" placeholder="全部" clearable style="width:140px">
            <el-option label="待处理" value="待处理" />
            <el-option label="处理中" value="处理中" />
            <el-option label="已救助" value="已救助" />
            <el-option label="已结案" value="已结案" />
            <el-option label="无法处理" value="无法处理" />
          </el-select>
        </el-form-item>
      </SearchForm>
    </el-card>

    <!-- 视图切换 -->
    <div class="view-switcher">
      <el-radio-group v-model="viewMode" size="default">
        <el-radio-button value="list">列表</el-radio-button>
        <el-radio-button value="map">地图</el-radio-button>
      </el-radio-group>
    </div>

    <!-- 列表视图 -->
    <el-card shadow="never" v-show="viewMode === 'list'">
      <div class="table-header">
        <div class="header-right">
          <el-button type="success" :icon="Download" :loading="exportLoading" @click="handleExport">导出</el-button>
        </div>
      </div>

      <el-alert v-if="selectedRows.length > 0" type="info" :closable="false" class="batch-bar">
        <div class="batch-bar-content">
          <span>已选择 <b>{{ selectedRows.length }}</b> 项</span>
          <div class="batch-bar-actions">
            <el-select v-model="batchStatus" placeholder="批量结案" style="width:150px" @change="handleBatchResolve">
              <el-option label="标记已救助" value="已救助" />
              <el-option label="标记已结案" value="已结案" />
              <el-option label="无法处理" value="无法处理" />
            </el-select>
            <el-button text @click="clearSelection">取消选择</el-button>
          </div>
        </div>
      </el-alert>

      <TableWrap>
      <el-table :data="list" v-loading="loading" stripe style="width:100%"
        ref="tableRef" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="50" />
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column label="上报人" width="100">
          <template #default="{ row }">{{ row.username || '—' }}</template>
        </el-table-column>
        <el-table-column prop="location" label="位置" min-width="160" show-overflow-tooltip />
        <el-table-column prop="animalCount" label="数量" width="70" />
        <el-table-column prop="status" label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="上报时间" width="170" />
        <el-table-column label="操作" width="260">
          <template #default="{ row }">
            <el-button size="small" type="primary" @click="openDetail(row)">详情</el-button>
            <el-button v-if="row.status === '待处理'" size="small" @click="handleAssign(row)">接单处理</el-button>
            <el-button v-if="row.status === '处理中'" size="small" type="warning" @click="handleResolve(row)">救助完成</el-button>
            <el-button v-if="row.status === '已救助'" size="small" type="success" @click="handleClose(row)">结案</el-button>
            <el-button v-if="row.status === '待处理' || row.status === '处理中'" size="small" type="info" @click="handleCannotResolve(row)">无法处理</el-button>
          </template>
        </el-table-column>
      </el-table>
      </TableWrap>

      <el-pagination
        v-model:current-page="page" v-model:page-size="size" :total="total"
        :page-sizes="[10, 20, 50]"
        :layout="isMobile ? 'prev, pager, next' : 'total, sizes, prev, pager, next, jumper'"
        :small="isMobile"
        @change="fetchList" class="pagination"
      />
    </el-card>

    <!-- 地图视图 -->
    <el-card shadow="never" v-show="viewMode === 'map'" class="map-card">
      <div class="map-legend">
        <div class="legend-title">图例</div>
        <div class="legend-items">
          <div class="legend-item">
            <span class="legend-dot" style="background:#f56c6c"></span>
            <span>待处理</span>
          </div>
          <div class="legend-item">
            <span class="legend-dot" style="background:#e6a23c"></span>
            <span>处理中</span>
          </div>
          <div class="legend-item">
            <span class="legend-dot" style="background:#2f6b4f"></span>
            <span>已救助</span>
          </div>
          <div class="legend-item">
            <span class="legend-dot" style="background:#67c23a"></span>
            <span>已结案</span>
          </div>
          <div class="legend-item">
            <span class="legend-dot" style="background:#909399"></span>
            <span>无法处理</span>
          </div>
        </div>
      </div>
      <div class="map-container" v-loading="mapLoading" element-loading-text="地图加载中...">
        <div ref="mapRef" class="map-canvas"></div>
        <div v-if="!mapLoading && mapData.length > 0 && coordCount === 0" class="map-empty">
          <el-empty description="暂无坐标数据" />
        </div>
      </div>
    </el-card>

    <!-- 详情弹窗 -->
    <el-dialog v-model="detailVisible" title="救助详情" :fullscreen="isMobile" :width="isMobile ? '92%' : '650px'">
      <div v-loading="detailLoading">
        <el-descriptions :column="1" border v-if="currentRow">
          <el-descriptions-item label="上报编号">{{ currentRow.id }}</el-descriptions-item>
          <el-descriptions-item label="上报人">{{ currentRow.username || '—' }}</el-descriptions-item>
          <el-descriptions-item label="位置">{{ currentRow.location }}</el-descriptions-item>
          <el-descriptions-item label="动物数量">{{ currentRow.animalCount }}</el-descriptions-item>
          <el-descriptions-item label="情况描述">{{ currentRow.description }}</el-descriptions-item>
          <el-descriptions-item label="当前状态">
            <el-tag :type="statusType(currentRow.status)">{{ currentRow.status }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="处理人">{{ currentRow.handlerName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="跟进记录">{{ currentRow.followNotes || '—' }}</el-descriptions-item>
        </el-descriptions>

        <!-- 救助现场图片 -->
        <div class="image-section" v-if="currentRow && imageList.length > 0">
          <div class="section-title">救助现场图片</div>
          <div class="image-list">
            <el-image
              v-for="(img, idx) in imageList"
              :key="idx"
              :src="img"
              :preview-src-list="imageList"
              :initial-index="idx"
              fit="cover"
              class="scene-image"
              preview-teleported
            />
          </div>
        </div>
      </div>
    </el-dialog>

    <!-- 操作弹窗 -->
    <el-dialog v-model="actionVisible" :title="actionTitle" :fullscreen="isMobile" :width="isMobile ? '92%' : '500px'">
      <el-form :model="actionForm" label-width="90px">
        <el-form-item label="跟进记录">
          <el-input v-model="actionForm.followNotes" type="textarea" :rows="4" :placeholder="actionPlaceholder" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="actionVisible = false">取消</el-button>
        <el-button type="primary" :loading="actionLoading" @click="submitAction">确认</el-button>
      </template>
    </el-dialog>

    <!-- 批量结案弹窗 -->
    <el-dialog v-model="batchResolveVisible" :title="batchResolveTitle" :fullscreen="isMobile" :width="isMobile ? '92%' : '500px'">
      <el-form :model="batchResolveForm" label-width="90px">
        <el-form-item label="跟进记录">
          <el-input v-model="batchResolveForm.followNotes" type="textarea" :rows="4" :placeholder="batchResolvePlaceholder" />
        </el-form-item>
        <div class="batch-tip">本次将批量处理 <b>{{ selectedRows.length }}</b> 条救助记录</div>
      </el-form>
      <template #footer>
        <el-button @click="batchResolveVisible = false">取消</el-button>
        <el-button type="primary" :loading="batchResolveLoading" @click="submitBatchResolve">确认</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onBeforeUnmount, watch, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Download } from '@element-plus/icons-vue'
import { getRescueListApi, getRescueDetailApi, handleRescueApi, resolveRescueApi, unableRescueApi, batchResolveRescuesApi, exportRescuesApi } from '@/api/rescue'
import { useMobile } from '@/composables/useMobile'
import TableWrap from '@/components/TableWrap.vue'
import { downloadBlob } from '@/utils/download'
import { loadAMap, createMap, isValidCoord } from '@/utils/amap'
import SearchForm from '@/components/SearchForm.vue'
import { assetUrl } from '@/utils/assetUrl'

const { isMobile } = useMobile()

// ---------- 视图模式 ----------
const viewMode = ref('list')

// ---------- 地图相关 ----------
const mapRef = ref(null)
let mapInstance = null
const mapLoading = ref(false)
const mapData = ref([])
const markers = ref([])
let infoWindow = null
const coordCount = computed(() => mapData.value.filter(r => isValidCoord(r.longitude, r.latitude)).length)

const statusColorMap = {
  '待处理': '#f56c6c',
  '处理中': '#e6a23c',
  '已救助': '#2f6b4f',
  '已结案': '#67c23a',
  '无法处理': '#909399'
}

const fetchMapData = async () => {
  mapLoading.value = true
  try {
    const params = { page: 1, size: 1000 }
    if (searchForm.keyword) params.keyword = searchForm.keyword
    if (searchForm.status) params.status = searchForm.status
    const res = await getRescueListApi(params)
    if (res.code === 200) {
      mapData.value = res.data.records || []
    }
  } catch (e) {
  } finally {
    mapLoading.value = false
  }
}

const initMap = async () => {
  if (mapInstance) return
  try {
    await loadAMap()
    mapInstance = await createMap(mapRef.value, { zoom: 11 })
    infoWindow = new window.AMap.InfoWindow({
      offset: new window.AMap.Pixel(0, -30),
      closeWhenClickMap: true
    })
    renderMarkers()
  } catch (e) {
  }
}

const clearMarkers = () => {
  if (mapInstance && markers.value.length > 0) {
    mapInstance.remove(markers.value)
    markers.value = []
  }
}

const renderMarkers = () => {
  if (!mapInstance) return
  clearMarkers()

  const validRecords = mapData.value.filter(r => isValidCoord(r.longitude, r.latitude))
  if (validRecords.length === 0) return

  const AMap = window.AMap
  const newMarkers = []

  validRecords.forEach(row => {
    const color = statusColorMap[row.status] || '#909399'
    const marker = new AMap.Marker({
      position: [Number(row.longitude), Number(row.latitude)],
      offset: new AMap.Pixel(-10, -20),
      content: `<div style="width:20px;height:20px;border-radius:50%;background:${color};border:2px solid #fff;box-shadow:0 2px 6px rgba(0,0,0,0.3);"></div>`
    })
    marker.on('click', () => openMarkerInfo(row, marker))
    newMarkers.push(marker)
  })

  mapInstance.add(newMarkers)
  markers.value = newMarkers

  // 自动缩放至所有 marker 范围
  if (newMarkers.length > 0) {
    mapInstance.setFitView(newMarkers, false, [60, 60, 60, 60])
  }
}

const openMarkerInfo = (row, marker) => {
  if (!infoWindow) return
  const escapeHtml = (s) => String(s ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;')
  const descSummary = (row.description || '').slice(0, 50) + ((row.description || '').length > 50 ? '...' : '')
  const content = `
    <div style="padding:8px;min-width:220px;font-size:13px;line-height:1.6;">
      <div style="margin-bottom:6px;"><b>位置：</b>${escapeHtml(row.location) || '—'}</div>
      <div style="margin-bottom:6px;"><b>动物数量：</b>${Number(row.animalCount) || 0}</div>
      <div style="margin-bottom:6px;"><b>状态：</b><span style="color:${statusColorMap[row.status] || '#909399'};font-weight:600;">${escapeHtml(row.status) || '—'}</span></div>
      <div style="margin-bottom:10px;color:#606266;"><b>描述：</b>${escapeHtml(descSummary) || '—'}</div>
      <div style="text-align:right;">
        <button id="map-detail-btn" style="padding:5px 12px;background:#2f6b4f;color:#fff;border:none;border-radius:4px;cursor:pointer;font-size:12px;">查看详情</button>
      </div>
    </div>
  `
  infoWindow.setContent(content)
  infoWindow.open(mapInstance, marker.getPosition())

  // 绑定查看详情按钮事件
  setTimeout(() => {
    const btn = document.getElementById('map-detail-btn')
    if (btn) {
      btn.onclick = (e) => {
        e.stopPropagation()
        infoWindow.close()
        openDetail(row)
      }
    }
  }, 0)
}

// 切换到地图视图时懒加载地图
watch(viewMode, async (val) => {
  if (val === 'map') {
    await nextTick()
    if (!mapInstance) {
      await fetchMapData()
      await initMap()
    } else {
      // 已初始化过，重新获取数据并渲染
      await fetchMapData()
      renderMarkers()
      // 触发地图 resize 以修正隐藏后的尺寸问题
      setTimeout(() => mapInstance?.resize(), 100)
    }
  }
})

// 搜索条件变更时，如果在地图视图则重新加载数据
watch([() => searchForm.keyword, () => searchForm.status], () => {
  if (viewMode.value === 'map') {
    fetchMapData().then(() => renderMarkers())
  }
})

// 组件销毁时清理地图
onBeforeUnmount(() => {
  if (mapInstance) {
    mapInstance.destroy()
    mapInstance = null
  }
})

const loading = ref(false)
const exportLoading = ref(false)
const list = ref([])
const page = ref(1)
const size = ref(10)
const total = ref(0)

// 多选相关
const tableRef = ref(null)
const selectedRows = ref([])
const batchStatus = ref('')

const handleSelectionChange = (selection) => {
  selectedRows.value = selection
}

const clearSelection = () => {
  tableRef.value?.clearSelection()
  batchStatus.value = ''
}

const searchForm = reactive({ keyword: '', status: '' })

const fetchList = async () => {
  loading.value = true
  try {
    const params = { page: page.value, size: size.value }
    if (searchForm.keyword) params.keyword = searchForm.keyword
    if (searchForm.status) params.status = searchForm.status
    const res = await getRescueListApi(params)
    if (res.code === 200) {
      list.value = res.data.records
      total.value = res.data.total
    }
  } catch (e) {
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  page.value = 1
  fetchList()
}

const handleReset = () => {
  searchForm.keyword = ''
  searchForm.status = ''
  page.value = 1
  fetchList()
}

const statusType = (status) => {
  const map = { '待处理': 'info', '处理中': 'warning', '已救助': 'primary', '已结案': 'success', '无法处理': 'danger' }
  return map[status] || 'info'
}

const detailVisible = ref(false)
const detailLoading = ref(false)
const currentRow = ref(null)
const imageList = computed(() => {
  if (!currentRow.value) return []
  const images = currentRow.value.images || currentRow.value.sceneImages || currentRow.value.imageUrls || []
  return (Array.isArray(images) ? images : (images ? [images] : [])).map(assetUrl)
})

const openDetail = async (row) => {
  detailVisible.value = true
  currentRow.value = row
  // 获取详情以确保包含完整图片数据
  detailLoading.value = true
  try {
    const res = await getRescueDetailApi(row.id)
    if (res.code === 200) {
      currentRow.value = res.data
    }
  } catch (e) {
    console.error('获取救助详情失败:', e)
  } finally {
    detailLoading.value = false
  }
}

const actionVisible = ref(false)
const actionLoading = ref(false)
const actionTarget = ref(null)
const actionForm = reactive({ followNotes: '' })
const actionType = ref('')

const actionTitle = computed(() => {
  const map = { 'assign': '接单处理', 'resolve': '救助完成', 'close': '结案', 'cannot': '无法处理' }
  return map[actionType.value] || ''
})
const actionPlaceholder = computed(() => {
  return actionType.value === 'cannot' ? '请说明无法处理的原因（必填）' : '填写跟进记录（可选）'
})

const handleAssign = (row) => {
  actionTarget.value = row; actionType.value = 'assign'
  actionForm.followNotes = ''; actionVisible.value = true
}
const handleResolve = (row) => {
  actionTarget.value = row; actionType.value = 'resolve'
  actionForm.followNotes = ''; actionVisible.value = true
}
const handleClose = (row) => {
  actionTarget.value = row; actionType.value = 'close'
  actionForm.followNotes = ''; actionVisible.value = true
}
const handleCannotResolve = (row) => {
  actionTarget.value = row; actionType.value = 'cannot'
  actionForm.followNotes = ''; actionVisible.value = true
}

const submitAction = async () => {
  if (actionType.value === 'cannot' && !actionForm.followNotes) {
    ElMessage.warning('无法处理时必须填写原因')
    return
  }
  actionLoading.value = true
  try {
    if (actionType.value === 'assign') {
      // 接单处理
      await handleRescueApi(actionTarget.value.id)
    } else if (actionType.value === 'cannot') {
      // 无法处理
      await unableRescueApi(actionTarget.value.id, { followNotes: actionForm.followNotes })
    } else {
      const statusMap = { 'resolve': '已救助', 'close': '已结案' }
      await resolveRescueApi(actionTarget.value.id, {
        status: statusMap[actionType.value],
        followNotes: actionForm.followNotes
      })
    }
    ElMessage.success('操作成功')
    actionVisible.value = false
    fetchList()
  } catch (e) {
  } finally {
    actionLoading.value = false
  }
}

// ---------- 批量结案 ----------
const batchResolveVisible = ref(false)
const batchResolveLoading = ref(false)
const batchResolveForm = reactive({ followNotes: '' })

const batchResolveTitle = computed(() => {
  const map = { '已救助': '批量标记已救助', '已结案': '批量标记已结案', '无法处理': '批量标记无法处理' }
  return map[batchStatus.value] || '批量结案'
})

const batchResolvePlaceholder = computed(() => {
  return batchStatus.value === '无法处理' ? '请说明无法处理的原因（必填）' : '填写跟进记录（可选）'
})

const handleBatchResolve = (status) => {
  const ids = selectedRows.value.map(r => r.id)
  if (ids.length === 0) return
  if (status === '无法处理') {
    // 无法处理需要填写原因
    batchResolveForm.followNotes = ''
    batchResolveVisible.value = true
  } else {
    // 其他状态直接确认
    ElMessageBox.confirm(`确认将选中的 ${ids.length} 条救助记录标记为"${status}"？`, '批量结案确认')
      .then(async () => {
        await doBatchResolve(ids, status, '')
      })
      .catch(() => {
        batchStatus.value = ''
      })
  }
}

const submitBatchResolve = async () => {
  if (batchStatus.value === '无法处理' && !batchResolveForm.followNotes) {
    ElMessage.warning('无法处理时必须填写原因')
    return
  }
  const ids = selectedRows.value.map(r => r.id)
  batchResolveLoading.value = true
  try {
    await doBatchResolve(ids, batchStatus.value, batchResolveForm.followNotes)
    batchResolveVisible.value = false
  } catch (e) {
  } finally {
    batchResolveLoading.value = false
  }
}

const doBatchResolve = async (ids, status, followNotes) => {
  await batchResolveRescuesApi(ids, status, followNotes)
  ElMessage.success('批量操作成功')
  clearSelection()
  fetchList()
}

// ---------- 导出 ----------
const buildExportParams = () => {
  const params = {}
  if (searchForm.keyword) params.keyword = searchForm.keyword
  if (searchForm.status) params.status = searchForm.status
  return params
}

const handleExport = () => {
  ElMessageBox.confirm('确定导出当前筛选条件下的数据吗？', '导出确认')
    .then(async () => {
      exportLoading.value = true
      try {
        const params = buildExportParams()
        const res = await exportRescuesApi(params)
        const timestamp = new Date().getTime()
        downloadBlob(res.data, `救助列表_${timestamp}.xlsx`)
        ElMessage.success('导出成功')
      } catch (e) {
      } finally {
        exportLoading.value = false
      }
    })
    .catch(() => {})
}

onMounted(() => fetchList())
</script>

<style scoped>
.page-title { font-size: 20px; color: #303133; margin-bottom: 20px; }
.search-card { margin-bottom: 16px; }
.table-header { display: flex; justify-content: flex-end; margin-bottom: 12px; }
.header-right { display: flex; gap: 10px; }
.pagination { margin-top: 20px; justify-content: flex-end; }
.batch-bar { margin-bottom: 12px; }
.batch-bar-content { display: flex; align-items: center; justify-content: space-between; width: 100%; }
.batch-bar-actions { display: flex; gap: 10px; align-items: center; }
.batch-bar-actions b { color: #2f6b4f; margin: 0 2px; }
.batch-tip { color: #909399; font-size: 13px; margin-top: -4px; }
.batch-tip b { color: #e6a23c; }
.image-section {
  margin-top: 20px;
  padding-top: 20px;
  border-top: 1px solid #ebeef5;
}
.section-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 12px;
}
.image-list {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}
.scene-image {
  width: 120px;
  height: 120px;
  border-radius: 6px;
  cursor: pointer;
  border: 1px solid #ebeef5;
}
@media (max-width: 768px) {
  .page-title { font-size: 17px; margin-bottom: 12px; }
  .search-form :deep(.el-form-item) { margin-bottom: 10px; display: block; }
  .search-form :deep(.el-form-item__content) { width: 100%; }
  .search-form :deep(.el-select) { width: 100% !important; }
  .scene-image {
    width: 80px;
    height: 80px;
  }
}

/* ---------- 视图切换 ---------- */
.view-switcher { margin-bottom: 12px; }

/* ---------- 地图视图 ---------- */
.map-card { position: relative; }
.map-legend {
  position: absolute;
  top: 20px;
  right: 32px;
  z-index: 10;
  background: rgba(255, 255, 255, 0.95);
  padding: 10px 14px;
  border-radius: 6px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
  font-size: 12px;
}
.legend-title {
  font-weight: 600;
  color: #303133;
  margin-bottom: 6px;
  font-size: 13px;
}
.legend-items {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.legend-item {
  display: flex;
  align-items: center;
  gap: 6px;
  color: #606266;
}
.legend-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  display: inline-block;
}
.map-container {
  position: relative;
  width: 100%;
  height: 500px;
}
.map-canvas {
  width: 100%;
  height: 100%;
}
.map-empty {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  z-index: 5;
}

@media (max-width: 768px) {
  .map-container { height: 280px !important; max-height: 50vh; }
  .map-canvas { height: 280px !important; }
  .map-legend {
    top: 12px;
    right: 12px;
    padding: 6px 10px;
  }
  .legend-items {
    flex-direction: row;
    flex-wrap: wrap;
    gap: 4px 10px;
  }
}
</style>
