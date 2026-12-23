<template>
  <div class="log-management">
    <h2 class="page-title">操作日志</h2>

    <el-card shadow="never" class="search-card">
      <SearchForm :form="searchForm" @search="handleSearch" @reset="handleReset">
        <el-form-item label="操作人">
          <el-input v-model="searchForm.username" placeholder="请输入操作人" clearable style="width:160px" />
        </el-form-item>
        <el-form-item label="操作类型">
          <el-select v-model="searchForm.action" placeholder="全部" clearable style="width:140px">
            <el-option label="审核领养" value="审核领养" />
            <el-option label="删除动物" value="删除动物" />
            <el-option label="禁启用用户" value="禁启用用户" />
            <el-option label="处理救助" value="处理救助" />
            <el-option label="发布资讯" value="发布资讯" />
            <el-option label="登录" value="登录" />
            <el-option label="其他" value="其他" />
          </el-select>
        </el-form-item>
        <el-form-item label="目标类型">
          <el-select v-model="searchForm.targetType" placeholder="全部" clearable style="width:140px">
            <el-option label="用户" value="用户" />
            <el-option label="动物" value="动物" />
            <el-option label="领养申请" value="领养申请" />
            <el-option label="救助" value="救助" />
            <el-option label="资讯" value="资讯" />
          </el-select>
        </el-form-item>
        <el-form-item label="时间范围">
          <el-date-picker
            v-model="searchForm.dateRange"
            type="datetimerange"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width:340px"
          />
        </el-form-item>
      </SearchForm>
    </el-card>

    <el-card shadow="never">
      <div class="table-header">
        <div class="header-right">
          <el-button type="success" :icon="Download" :loading="exportLoading" @click="handleExport">导出</el-button>
        </div>
      </div>

      <el-table :data="list" v-loading="loading" stripe style="width:100%">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="username" label="操作人" width="120" />
        <el-table-column prop="action" label="操作类型" width="130">
          <template #default="{ row }">
            <el-tag :type="actionType(row.action)">{{ row.action }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="targetType" label="目标类型" width="100" />
        <el-table-column prop="targetId" label="目标ID" width="80" />
        <el-table-column prop="detail" label="操作详情" min-width="250" show-overflow-tooltip />
        <el-table-column prop="ipAddress" label="IP地址" width="140" />
        <el-table-column prop="createTime" label="操作时间" width="170" sortable="custom" />
        <el-table-column label="操作" width="100">
          <template #default="{ row }">
            <el-button size="small" type="primary" @click="openDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="page" v-model:page-size="size" :total="total"
        :page-sizes="[10, 20, 50, 100]"
        :layout="isMobile ? 'prev, pager, next' : 'total, sizes, prev, pager, next, jumper'"
        :small="isMobile"
        @change="fetchList" class="pagination"
      />
    </el-card>

    <!-- 详情弹窗 -->
    <el-dialog v-model="detailVisible" title="日志详情" :width="isMobile ? '92%' : '600px'">
      <el-descriptions :column="1" border v-if="currentRow">
        <el-descriptions-item label="日志ID">{{ currentRow.id }}</el-descriptions-item>
        <el-descriptions-item label="操作人">{{ currentRow.username }}</el-descriptions-item>
        <el-descriptions-item label="操作类型">
          <el-tag :type="actionType(currentRow.action)">{{ currentRow.action }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="目标类型">{{ currentRow.targetType || '—' }}</el-descriptions-item>
        <el-descriptions-item label="目标ID">{{ currentRow.targetId || '—' }}</el-descriptions-item>
        <el-descriptions-item label="操作详情">
          <div class="detail-text">{{ currentRow.detail || '—' }}</div>
        </el-descriptions-item>
        <el-descriptions-item label="IP地址">{{ currentRow.ipAddress || '—' }}</el-descriptions-item>
        <el-descriptions-item label="请求方法">{{ currentRow.method || '—' }}</el-descriptions-item>
        <el-descriptions-item label="请求路径">{{ currentRow.path || '—' }}</el-descriptions-item>
        <el-descriptions-item label="操作时间">{{ currentRow.createTime }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Download } from '@element-plus/icons-vue'
import { getLogListApi, exportOperationLogsApi } from '@/api/log'
import { useMobile } from '@/composables/useMobile'
import { downloadBlob } from '@/utils/download'
import SearchForm from '@/components/SearchForm.vue'

const { isMobile } = useMobile()

const loading = ref(false)
const exportLoading = ref(false)
const list = ref([])
const page = ref(1)
const size = ref(10)
const total = ref(0)

const searchForm = reactive({
  username: '',
  action: '',
  targetType: '',
  dateRange: []
})

const fetchList = async () => {
  loading.value = true
  try {
    const params = { page: page.value, size: size.value }
    if (searchForm.username) params.username = searchForm.username
    if (searchForm.action) params.action = searchForm.action
    if (searchForm.targetType) params.targetType = searchForm.targetType
    if (searchForm.dateRange && searchForm.dateRange.length === 2) {
      params.startTime = searchForm.dateRange[0]
      params.endTime = searchForm.dateRange[1]
    }
    const res = await getLogListApi(params)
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
  searchForm.username = ''
  searchForm.action = ''
  searchForm.targetType = ''
  searchForm.dateRange = []
  page.value = 1
  fetchList()
}

const actionType = (action) => {
  const map = { '审核领养': 'warning', '删除动物': 'danger', '禁启用用户': 'danger', '处理救助': 'primary', '发布资讯': 'success', '登录': 'success' }
  return map[action] || 'info'
}

const detailVisible = ref(false)
const currentRow = ref(null)
const openDetail = (row) => {
  currentRow.value = row
  detailVisible.value = true
}

// ---------- 导出 ----------
const buildExportParams = () => {
  const params = {}
  if (searchForm.username) params.username = searchForm.username
  if (searchForm.action) params.action = searchForm.action
  if (searchForm.targetType) params.targetType = searchForm.targetType
  if (searchForm.dateRange && searchForm.dateRange.length === 2) {
    params.startTime = searchForm.dateRange[0]
    params.endTime = searchForm.dateRange[1]
  }
  return params
}

const handleExport = () => {
  ElMessageBox.confirm('确定导出当前筛选条件下的数据吗？', '导出确认')
    .then(async () => {
      exportLoading.value = true
      try {
        const params = buildExportParams()
        const res = await exportOperationLogsApi(params)
        const timestamp = new Date().getTime()
        downloadBlob(res.data, `操作日志_${timestamp}.xlsx`)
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
.detail-text {
  white-space: pre-wrap;
  word-break: break-all;
  line-height: 1.6;
}
@media (max-width: 768px) {
  .page-title { font-size: 17px; margin-bottom: 12px; }
}
</style>
