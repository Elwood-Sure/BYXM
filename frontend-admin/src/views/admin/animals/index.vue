<template>
  <div class="animal-management">
    <h2 class="page-title">动物管理</h2>

    <el-card shadow="never" class="search-card">
      <SearchForm :form="searchForm" @search="handleSearch" @reset="handleReset">
        <el-form-item label="关键词">
          <el-input v-model="searchForm.keyword" placeholder="名称/品种" clearable style="width:180px" />
        </el-form-item>
        <el-form-item label="物种">
          <el-select v-model="searchForm.species" placeholder="全部" clearable style="width:120px">
            <el-option label="猫" value="猫" />
            <el-option label="狗" value="狗" />
            <el-option label="其他" value="其他" />
          </el-select>
        </el-form-item>
        <el-form-item label="性别">
          <el-select v-model="searchForm.gender" placeholder="全部" clearable style="width:100px">
            <el-option label="公" value="公" />
            <el-option label="母" value="母" />
            <el-option label="未知" value="未知" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="searchForm.status" placeholder="全部" clearable style="width:120px">
            <el-option label="待领养" value="待领养" />
            <el-option label="已领养" value="已领养" />
          </el-select>
        </el-form-item>
        <el-form-item label="年龄">
          <el-input v-model="searchForm.minAge" placeholder="最小" clearable style="width:80px" />
          <span style="margin:0 6px">-</span>
          <el-input v-model="searchForm.maxAge" placeholder="最大" clearable style="width:80px" />
        </el-form-item>
        <el-form-item label="疫苗">
          <el-select v-model="searchForm.vaccinated" placeholder="全部" clearable style="width:100px">
            <el-option label="已疫苗" value="是" />
            <el-option label="未疫苗" value="否" />
          </el-select>
        </el-form-item>
        <el-form-item label="绝育">
          <el-select v-model="searchForm.sterilized" placeholder="全部" clearable style="width:100px">
            <el-option label="已绝育" value="是" />
            <el-option label="未绝育" value="否" />
          </el-select>
        </el-form-item>
      </SearchForm>
    </el-card>

    <el-card shadow="never">
      <div class="table-header">
        <div class="header-left">
          <el-button type="success" :icon="Plus" @click="openDialog()">新增动物</el-button>
        </div>
        <div class="header-right">
          <el-button type="success" :icon="Download" :loading="exportLoading" @click="handleExport">导出</el-button>
        </div>
      </div>

      <el-alert v-if="selectedRows.length > 0" type="info" :closable="false" class="batch-bar">
        <div class="batch-bar-content">
          <span>已选择 <b>{{ selectedRows.length }}</b> 项</span>
          <div class="batch-bar-actions">
            <el-select v-model="batchStatus" placeholder="批量状态变更" style="width:150px" @change="handleBatchStatus">
              <el-option label="标记已领养" value="已领养" />
              <el-option label="恢复待领养" value="待领养" />
            </el-select>
            <el-button type="danger" @click="handleBatchDelete">批量删除</el-button>
            <el-button text @click="clearSelection">取消选择</el-button>
          </div>
        </div>
      </el-alert>

      <el-table :data="list" v-loading="loading" stripe style="width:100%" @sort-change="handleSortChange"
        ref="tableRef" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="50" />
        <el-table-column prop="id" label="ID" width="70" sortable="custom" />
        <el-table-column prop="name" label="名称" width="120" />
        <el-table-column prop="species" label="物种" width="80" />
        <el-table-column prop="breed" label="品种" min-width="120" />
        <el-table-column prop="age" label="年龄" width="100" />
        <el-table-column prop="gender" label="性别" width="70" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === '已领养' ? 'success' : 'primary'">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="170" sortable="custom" />
        <el-table-column label="操作" width="220">
          <template #default="{ row }">
            <el-button size="small" @click="openDialog(row)">编辑</el-button>
            <el-button size="small" :type="row.status === '待领养' ? 'warning' : 'info'"
              @click="toggleStatus(row)">
              {{ row.status === '待领养' ? '标记已领养' : '恢复待领养' }}
            </el-button>
            <el-popconfirm title="确认删除此动物？" @confirm="handleDelete(row.id)">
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

    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑动物' : '新增动物'" :width="isMobile ? '92%' : '600px'" @close="resetForm">
      <el-form :model="form" :rules="rules" ref="formRef" label-width="90px">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="名称" prop="name">
              <el-input v-model="form.name" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="物种" prop="species">
              <el-select v-model="form.species" style="width:100%">
                <el-option label="猫" value="猫" />
                <el-option label="狗" value="狗" />
                <el-option label="其他" value="其他" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="品种" prop="breed">
              <el-input v-model="form.breed" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="年龄">
              <el-input v-model="form.age" placeholder="如：2岁" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="性别" prop="gender">
              <el-select v-model="form.gender" style="width:100%">
                <el-option label="公" value="公" />
                <el-option label="母" value="母" />
                <el-option label="未知" value="未知" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="体型">
              <el-select v-model="form.size" style="width:100%">
                <el-option label="小型" value="小型" />
                <el-option label="中型" value="中型" />
                <el-option label="大型" value="大型" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="已疫苗">
              <el-select v-model="form.vaccinated" style="width:100%">
                <el-option label="是" value="是" />
                <el-option label="否" value="否" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="已绝育">
              <el-select v-model="form.sterilized" style="width:100%">
                <el-option label="是" value="是" />
                <el-option label="否" value="否" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="健康状况">
              <el-input v-model="form.healthStatus" placeholder="健康" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="位置">
          <el-input v-model="form.shelterLocation" placeholder="救助站所在位置" />
        </el-form-item>
        <el-form-item label="紧急程度">
          <el-select v-model="form.urgency" placeholder="普通" clearable>
            <el-option label="普通" value="普通" />
            <el-option label="紧急" value="紧急" />
            <el-option label="特急" value="特急" />
          </el-select>
        </el-form-item>
        <el-form-item label="驱虫">
          <el-input v-model="form.deworming" placeholder="如：2026-09 已驱虫" />
        </el-form-item>
        <el-form-item label="治疗记录">
          <el-input v-model="form.treatmentRecord" type="textarea" :rows="2" placeholder="诊疗/用药记录" />
        </el-form-item>
        <el-form-item label="救助故事">
          <el-input v-model="form.rescueStory" type="textarea" :rows="2" placeholder="被发现与救助经过" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="form.description" type="textarea" :rows="3" maxlength="500" show-word-limit />
        </el-form-item>
        <el-form-item label="图片">
          <el-upload :action="uploadAction" list-type="picture-card" :headers="uploadHeaders"
            :file-list="imageFileList" :before-upload="beforeUpload"
            :on-success="handleUploadSuccess" :on-remove="handleUploadRemove" multiple accept="image/*">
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
import request from '@/api/request'
import { getToken } from '@/utils/auth'
import { useMobile } from '@/composables/useMobile'
import { downloadBlob } from '@/utils/download'
import SearchForm from '@/components/SearchForm.vue'
import { batchRemoveAnimalsApi, batchUpdateAnimalStatusApi, exportAnimalsApi } from '@/api/animal'

const { isMobile } = useMobile()

const loading = ref(false)
const exportLoading = ref(false)
const list = ref([])
const page = ref(1)
const size = ref(10)
const total = ref(0)
const sortField = ref('create_time')
const sortOrder = ref('desc')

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
  species: '',
  gender: '',
  status: '',
  minAge: '',
  maxAge: '',
  vaccinated: '',
  sterilized: ''
})

const uploadHeaders = computed(() => ({ Authorization: `Bearer ${getToken()}` }))

const fetchList = async () => {
  loading.value = true
  try {
    const params = { page: page.value, size: size.value, sortField: sortField.value, sortOrder: sortOrder.value }
    if (searchForm.keyword) params.keyword = searchForm.keyword
    if (searchForm.species) params.species = searchForm.species
    if (searchForm.gender) params.gender = searchForm.gender
    if (searchForm.status) params.status = searchForm.status
    if (searchForm.minAge) params.minAge = searchForm.minAge
    if (searchForm.maxAge) params.maxAge = searchForm.maxAge
    if (searchForm.vaccinated) params.vaccinated = searchForm.vaccinated
    if (searchForm.sterilized) params.sterilized = searchForm.sterilized
    const res = await request.get('/api/admin/animals', { params })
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
  searchForm.species = ''
  searchForm.gender = ''
  searchForm.status = ''
  searchForm.minAge = ''
  searchForm.maxAge = ''
  searchForm.vaccinated = ''
  searchForm.sterilized = ''
  page.value = 1
  fetchList()
}

const handleSortChange = ({ prop, order }) => {
  sortField.value = prop === 'id' ? 'id' : 'create_time'
  sortOrder.value = order === 'ascending' ? 'asc' : 'desc'
  fetchList()
}

const dialogVisible = ref(false)
const isEdit = ref(false)
const editId = ref(null)
const submitting = ref(false)
const formRef = ref(null)

const form = reactive({
  name: '', species: '', breed: '', age: '', gender: '', size: '',
  healthStatus: '', vaccinated: '否', sterilized: '否',
  description: '', shelterLocation: '', deworming: '', treatmentRecord: '', rescueStory: '', urgency: '普通', imageUrls: ''
})

const rules = {
  name: [{ required: true, message: '请输入名称', trigger: 'blur' }],
  species: [{ required: true, message: '请选择物种', trigger: 'change' }],
  gender: [{ required: true, message: '请选择性别', trigger: 'change' }]
}

const uploadAction = `${import.meta.env.VITE_API_BASE_URL || ''}/api/admin/file/upload`
const imageFileList = ref([])

const beforeUpload = (file) => {
  const okType = ['image/jpeg', 'image/png', 'image/webp'].includes(file.type)
  if (!okType) {
    ElMessage.error('仅支持 jpg/png/webp')
    return false
  }
  if (file.size > 2 * 1024 * 1024) {
    ElMessage.error('图片不能超过 2MB')
    return false
  }
  return true
}

const openDialog = (row) => {
  if (row) {
    isEdit.value = true; editId.value = row.id
    Object.assign(form, {
      name: row.name, species: row.species, breed: row.breed || '',
      age: row.age || '', gender: row.gender || '', size: row.size || '',
      healthStatus: row.healthStatus || '', vaccinated: row.vaccinated || '否',
      sterilized: row.sterilized || '否', description: row.description || '', deworming: row.deworming || '', treatmentRecord: row.treatmentRecord || '', rescueStory: row.rescueStory || '', urgency: row.urgency || '普通',
      shelterLocation: row.shelterLocation || '', imageUrls: row.imageUrls || ''
    })
    imageFileList.value = (row.imageUrls || '')
      .split(',')
      .filter(Boolean)
      .map((url, i) => ({ name: `img-${i}`, url }))
  } else {
    isEdit.value = false; editId.value = null; resetForm()
    imageFileList.value = []
  }
  dialogVisible.value = true
}

const resetForm = () => {
  Object.assign(form, {
    name: '', species: '', breed: '', age: '', gender: '', size: '',
    healthStatus: '', vaccinated: '否', sterilized: '否',
    description: '', shelterLocation: '', deworming: '', treatmentRecord: '', rescueStory: '', urgency: '普通', imageUrls: ''
  })
  imageFileList.value = []
}

const handleUploadSuccess = (res) => {
  if (res.code === 200) {
    const url = res?.data?.url || res.data
    form.imageUrls = form.imageUrls ? form.imageUrls + ',' + url : url
  }
}

const handleUploadRemove = (file) => {
  const url = file.response?.data?.url || file.response?.data || file.url
  if (url && form.imageUrls) {
    const urls = form.imageUrls.split(',').filter(Boolean)
    form.imageUrls = urls.filter(u => u !== url).join(',')
  }
}

const handleSubmit = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    submitting.value = true
    try {
      const dto = { ...form }
      if (isEdit.value) {
        await request.put(`/api/admin/animals/${editId.value}`, dto)
        ElMessage.success('更新成功')
      } else {
        await request.post('/api/admin/animals', dto)
        ElMessage.success('新增成功')
      }
      dialogVisible.value = false; fetchList()
    } catch (e) {
    } finally {
      submitting.value = false
    }
  })
}

const toggleStatus = async (row) => {
  const newStatus = row.status === '待领养' ? '已领养' : '待领养'
  try {
    await request.patch(`/api/admin/animals/${row.id}/status`, { status: newStatus })
    ElMessage.success('状态更新成功')
    fetchList()
  } catch (e) {
  }
}

const handleDelete = async (id) => {
  try {
    await request.delete(`/api/admin/animals/${id}`)
    ElMessage.success('删除成功')
    fetchList()
  } catch (e) {
  }
}

// ---------- 批量操作 ----------
const handleBatchDelete = () => {
  const ids = selectedRows.value.map(r => r.id)
  ElMessageBox.confirm(`确认删除选中的 ${ids.length} 个动物？此操作不可恢复`, '批量删除确认', { type: 'warning' })
    .then(async () => {
      try {
        await batchRemoveAnimalsApi(ids)
        ElMessage.success('批量删除成功')
        clearSelection()
        fetchList()
      } catch (e) {
      }
    })
    .catch(() => {})
}

const handleBatchStatus = (status) => {
  const ids = selectedRows.value.map(r => r.id)
  ElMessageBox.confirm(`确认将选中的 ${ids.length} 个动物状态变更为"${status}"？`, '批量状态变更确认')
    .then(async () => {
      try {
        await batchUpdateAnimalStatusApi(ids, status)
        ElMessage.success('批量状态变更成功')
        clearSelection()
        fetchList()
      } catch (e) {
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
  if (searchForm.species) params.species = searchForm.species
  if (searchForm.gender) params.gender = searchForm.gender
  if (searchForm.status) params.status = searchForm.status
  if (searchForm.minAge) params.minAge = searchForm.minAge
  if (searchForm.maxAge) params.maxAge = searchForm.maxAge
  if (searchForm.vaccinated) params.vaccinated = searchForm.vaccinated
  if (searchForm.sterilized) params.sterilized = searchForm.sterilized
  return params
}

const handleExport = () => {
  ElMessageBox.confirm('确定导出当前筛选条件下的数据吗？', '导出确认')
    .then(async () => {
      exportLoading.value = true
      try {
        const params = buildExportParams()
        const res = await exportAnimalsApi(params)
        const timestamp = new Date().getTime()
        downloadBlob(res.data, `动物列表_${timestamp}.xlsx`)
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
.table-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
.header-left { display: flex; gap: 10px; }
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
  :deep(.el-col-12), :deep(.el-col-8) { width: 100% !important; }
  :deep(.el-dialog) { max-width: 92%; }
}
</style>