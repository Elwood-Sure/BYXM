<template>
  <div class="login-log-management">
    <h2 class="page-title">登录日志</h2>

    <el-card shadow="never" class="search-card">
      <SearchForm :form="searchForm" @search="handleSearch" @reset="handleReset">
        <el-form-item label="用户名">
          <el-input v-model="searchForm.username" placeholder="请输入用户名" clearable style="width:160px" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="searchForm.status" placeholder="全部" clearable style="width:120px">
            <el-option label="成功" value="成功" />
            <el-option label="失败" value="失败" />
          </el-select>
        </el-form-item>
        <el-form-item label="登录类型">
          <el-select v-model="searchForm.loginType" placeholder="全部" clearable style="width:120px">
            <el-option label="登录" value="登录" />
            <el-option label="登出" value="登出" />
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
        <el-button type="success" :icon="Download" :loading="exportLoading" @click="handleExport">导出</el-button>
      </div>

      <el-table :data="list" v-loading="loading" stripe style="width:100%">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="username" label="用户名" width="140" />
        <el-table-column prop="role" label="角色" width="120" />
        <el-table-column prop="loginType" label="登录类型" width="100" />
        <el-table-column prop="ipAddress" label="IP地址" width="140" />
        <el-table-column prop="status" label="状态" width="90">
          <template #default="{ row }">
            <StatusTag :status="row.status" />
          </template>
        </el-table-column>
        <el-table-column prop="failReason" label="失败原因" min-width="160" show-overflow-tooltip>
          <template #default="{ row }">{{ row.failReason || '—' }}</template>
        </el-table-column>
        <el-table-column prop="loginTime" label="登录时间" width="170" />
      </el-table>

      <el-pagination
        v-model:current-page="page" v-model:page-size="size" :total="total"
        :page-sizes="[10, 20, 50, 100]"
        :layout="isMobile ? 'prev, pager, next' : 'total, sizes, prev, pager, next, jumper'"
        :small="isMobile"
        @change="fetchList" class="pagination"
      />
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Download } from '@element-plus/icons-vue'
import { getLoginLogListApi, exportLoginLogsApi } from '@/api/loginLog'
import { useMobile } from '@/composables/useMobile'
import { downloadBlob } from '@/utils/download'
import SearchForm from '@/components/SearchForm.vue'
import StatusTag from '@/components/StatusTag.vue'

const { isMobile } = useMobile()

const loading = ref(false)
const exportLoading = ref(false)
const list = ref([])
const page = ref(1)
const size = ref(20)
const total = ref(0)

const searchForm = reactive({
  username: '',
  status: '',
  loginType: '',
  dateRange: []
})

const buildParams = () => {
  const params = { page: page.value, size: size.value }
  if (searchForm.username) params.username = searchForm.username
  if (searchForm.status) params.status = searchForm.status
  if (searchForm.loginType) params.loginType = searchForm.loginType
  if (searchForm.dateRange && searchForm.dateRange.length === 2) {
    params.startTime = searchForm.dateRange[0]
    params.endTime = searchForm.dateRange[1]
  }
  return params
}

const fetchList = async () => {
  loading.value = true
  try {
    const params = buildParams()
    const res = await getLoginLogListApi(params)
    if (res.code === 200) {
      list.value = res.data.records
      total.value = res.data.total
    }
  } catch (e) {
    ElMessage.error('获取登录日志列表失败')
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
  searchForm.status = ''
  searchForm.loginType = ''
  searchForm.dateRange = []
  page.value = 1
  fetchList()
}

const handleExport = () => {
  ElMessageBox.confirm('确定导出当前筛选条件下的数据吗？', '导出确认')
    .then(async () => {
      exportLoading.value = true
      try {
        const params = buildParams()
        delete params.page
        delete params.size
        const res = await exportLoginLogsApi(params)
        const timestamp = new Date().getTime()
        downloadBlob(res.data, `登录日志_${timestamp}.xlsx`)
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
.pagination { margin-top: 20px; justify-content: flex-end; }
@media (max-width: 768px) {
  .page-title { font-size: 17px; margin-bottom: 12px; }
  .search-form :deep(.el-form-item) { margin-bottom: 10px; display: block; }
  .search-form :deep(.el-form-item__content) { width: 100%; }
  .search-form :deep(.el-select) { width: 100% !important; }
}
</style>
