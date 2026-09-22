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

    <el-card shadow="never">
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

      <el-pagination
        v-model:page="page" v-model:size="size" :total="total"
        :page-sizes="[10, 20, 50]"
        :layout="isMobile ? 'prev, pager, next' : 'total, sizes, prev, pager, next, jumper'"
        :small="isMobile"
        @change="fetchList" class="pagination"
      />
    </el-card>

    <!-- 详情弹窗 -->
    <el-dialog v-model="detailVisible" title="救助详情" :width="isMobile ? '92%' : '650px'">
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
    <el-dialog v-model="actionVisible" :title="actionTitle" :width="isMobile ? '92%' : '500px'">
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
    <el-dialog v-model="batchResolveVisible" :title="batchResolveTitle" :width="isMobile ? '92%' : '500px'">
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
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Download } from '@element-plus/icons-vue'
import { getRescueListApi, getRescueDetailApi, handleRescueApi, resolveRescueApi, unableRescueApi, batchResolveRescuesApi, exportRescuesApi } from '@/api/rescue'
import { useMobile } from '@/composables/useMobile'
import { downloadBlob } from '@/utils/download'
import SearchForm from '@/components/SearchForm.vue'
import { assetUrl } from '@/utils/assetUrl'

const { isMobile } = useMobile()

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
    ElMessage.error('获取列表失败')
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
    ElMessage.error(e?.message || '操作失败')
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
    ElMessage.error(e?.message || '操作失败')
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
        ElMessage.error('导出失败')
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
.batch-bar-actions b { color: #409eff; margin: 0 2px; }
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
</style>
