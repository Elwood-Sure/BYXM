<template>
  <div class="news-management">
    <h2 class="page-title">资讯管理</h2>

    <el-card shadow="never" class="search-card">
      <el-form :model="searchForm" :inline="!isMobile" class="search-form">
        <el-form-item label="关键词">
          <el-input v-model="searchForm.keyword" placeholder="标题关键词" clearable @change="fetchList" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="searchForm.status" placeholder="全部" clearable @change="fetchList" style="width:120px">
            <el-option label="发布" value="发布" />
            <el-option label="下架" value="下架" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="fetchList">查询</el-button>
          <el-button type="success" @click="openDialog()">+ 发布资讯</el-button>
        </el-form-item>
      </el-form>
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
            <el-select v-model="batchStatus" placeholder="批量状态变更" style="width:150px" @change="handleBatchStatus">
              <el-option label="批量发布" value="发布" />
              <el-option label="批量下架" value="下架" />
            </el-select>
            <el-button type="danger" @click="handleBatchDelete">批量删除</el-button>
            <el-button text @click="clearSelection">取消选择</el-button>
          </div>
        </div>
      </el-alert>

      <el-table :data="list" v-loading="loading" stripe style="width:100%"
        ref="tableRef" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="50" />
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="title" label="标题" min-width="200" show-overflow-tooltip />
        <el-table-column prop="summary" label="摘要" min-width="200" show-overflow-tooltip />
        <el-table-column prop="author" label="作者" width="120" />
        <el-table-column prop="status" label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === '发布' ? 'success' : 'info'">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="发布时间" width="170" />
        <el-table-column label="操作" width="240">
          <template #default="{ row }">
            <el-button size="small" @click="openDialog(row)">编辑</el-button>
            <el-button size="small" :type="row.status === '发布' ? 'warning' : 'success'"
              @click="toggleStatus(row)">
              {{ row.status === '发布' ? '下架' : '上架' }}
            </el-button>
            <el-popconfirm title="确认删除此资讯？" @confirm="handleDelete(row.id)">
              <template #reference>
                <el-button size="small" type="danger">删除</el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="page"
        v-model:page-size="size"
        :total="total"
        :page-sizes="[10, 20, 50]"
        :layout="isMobile ? 'prev, pager, next' : 'total, sizes, prev, pager, next, jumper'"
        :small="isMobile"
        @change="fetchList"
        class="pagination"
      />
    </el-card>

    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑资讯' : '发布资讯'" :width="isMobile ? '92%' : '640px'" @close="resetForm">
      <el-form :model="form" :rules="rules" ref="formRef" label-width="90px">
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" maxlength="100" show-word-limit />
        </el-form-item>
        <el-form-item label="作者" prop="author">
          <el-input v-model="form.author" placeholder="运营组" />
        </el-form-item>
        <el-form-item label="摘要" prop="summary">
          <el-input v-model="form.summary" type="textarea" :rows="2" maxlength="255" show-word-limit />
        </el-form-item>
        <el-form-item label="正文" prop="content">
          <RichEditor v-model:value="form.content" :height="400" placeholder="请输入资讯正文内容..." />
        </el-form-item>
        <el-form-item label="封面图">
          <el-upload action="/api/admin/file/upload" list-type="picture-card" :headers="uploadHeaders"
            :on-success="handleUploadSuccess" :on-remove="handleUploadRemove" accept="image/*">
            <el-icon><Plus /></el-icon>
          </el-upload>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Download } from '@element-plus/icons-vue'
import RichEditor from '@/components/RichEditor.vue'
import request from '@/api/request'
import { getToken } from '@/utils/auth'
import { useMobile } from '@/composables/useMobile'
import { downloadBlob } from '@/utils/download'
import { batchRemoveNewsApi, batchUpdateNewsStatusApi, exportNewsApi } from '@/api/news'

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

const searchForm = reactive({
  keyword: '',
  status: ''
})

const uploadHeaders = computed(() => ({ Authorization: `Bearer ${getToken()}` }))

const fetchList = async () => {
  loading.value = true
  try {
    const params = { page: page.value, size: size.value }
    if (searchForm.keyword) params.keyword = searchForm.keyword
    if (searchForm.status) params.status = searchForm.status
    const res = await request.get('/api/admin/news', { params })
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

const dialogVisible = ref(false)
const isEdit = ref(false)
const editId = ref(null)
const submitting = ref(false)
const formRef = ref(null)

const form = reactive({
  title: '', coverUrl: '', summary: '', content: '', author: ''
})

const rules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  content: [{ required: true, message: '请输入正文内容', trigger: 'blur' }]
}

const openDialog = (row) => {
  if (row) {
    isEdit.value = true; editId.value = row.id
    Object.assign(form, {
      title: row.title, coverUrl: row.coverUrl || '',
      summary: row.summary || '', content: row.content || '', author: row.author || ''
    })
  } else {
    isEdit.value = false; editId.value = null; resetForm()
  }
  dialogVisible.value = true
}

const resetForm = () => {
  Object.assign(form, { title: '', coverUrl: '', summary: '', content: '', author: '' })
}

const handleUploadSuccess = (res) => {
  if (res.code === 200) {
    form.coverUrl = res.data
  }
}

const handleUploadRemove = () => {
  form.coverUrl = ''
}

const handleSubmit = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    submitting.value = true
    try {
      const dto = { ...form }
      if (isEdit.value) {
        await request.put(`/api/admin/news/${editId.value}`, dto)
        ElMessage.success('更新成功')
      } else {
        await request.post('/api/admin/news', dto)
        ElMessage.success('发布成功')
      }
      dialogVisible.value = false; fetchList()
    } catch (e) {
      ElMessage.error(e?.message || '操作失败')
    } finally {
      submitting.value = false
    }
  })
}

const toggleStatus = async (row) => {
  const newStatus = row.status === '发布' ? '下架' : '发布'
  try {
    await request.patch(`/api/admin/news/${row.id}/status`, { status: newStatus })
    ElMessage.success('状态更新成功')
    fetchList()
  } catch (e) {
    ElMessage.error(e?.message || '操作失败')
  }
}

const handleDelete = async (id) => {
  try {
    await request.delete(`/api/admin/news/${id}`)
    ElMessage.success('删除成功')
    fetchList()
  } catch (e) {
    ElMessage.error('删除失败')
  }
}

// ---------- 批量操作 ----------
const handleBatchDelete = () => {
  const ids = selectedRows.value.map(r => r.id)
  if (ids.length === 0) return
  ElMessageBox.confirm(`确认删除选中的 ${ids.length} 条资讯？此操作不可恢复`, '批量删除确认', { type: 'warning' })
    .then(async () => {
      try {
        await batchRemoveNewsApi(ids)
        ElMessage.success('批量删除成功')
        clearSelection()
        fetchList()
      } catch (e) {
        ElMessage.error(e?.message || '批量删除失败')
      }
    })
    .catch(() => {})
}

const handleBatchStatus = (status) => {
  const ids = selectedRows.value.map(r => r.id)
  if (ids.length === 0) return
  const actionText = status === '发布' ? '发布' : '下架'
  ElMessageBox.confirm(`确认批量${actionText}选中的 ${ids.length} 条资讯？`, '批量状态变更确认')
    .then(async () => {
      try {
        await batchUpdateNewsStatusApi(ids, status)
        ElMessage.success(`批量${actionText}成功`)
        clearSelection()
        fetchList()
      } catch (e) {
        ElMessage.error(e?.message || '操作失败')
      }
    })
    .catch(() => {
      batchStatus.value = ''
    })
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
        const res = await exportNewsApi(params)
        const timestamp = new Date().getTime()
        downloadBlob(res.data, `资讯列表_${timestamp}.xlsx`)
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
@media (max-width: 768px) {
  .page-title { font-size: 17px; margin-bottom: 12px; }
  .search-form :deep(.el-form-item) { margin-bottom: 10px; display: block; }
  .search-form :deep(.el-form-item__content) { width: 100%; }
  .search-form :deep(.el-select) { width: 100% !important; }
  :deep(.el-dialog) { max-width: 92%; }
}
</style>