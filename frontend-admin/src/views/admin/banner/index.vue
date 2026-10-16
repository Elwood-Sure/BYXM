<template>
  <div class="banner-management">
    <h2 class="page-title">轮播图管理</h2>

    <PageCard>
      <template #header>
        <el-form :model="searchForm" :inline="!isMobile" class="search-form">
          <el-form-item label="状态">
            <el-select v-model="searchForm.status" placeholder="全部" clearable @change="fetchList" style="width: 120px">
              <el-option label="启用" value="启用" />
              <el-option label="禁用" value="禁用" />
            </el-select>
          </el-form-item>
          <el-form-item label="位置">
            <el-select v-model="searchForm.position" placeholder="全部" clearable @change="fetchList" style="width: 120px">
              <el-option label="首页" value="home" />
              <el-option label="H5端" value="h5" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="fetchList">查询</el-button>
          </el-form-item>
        </el-form>
      </template>
      <template #extra>
        <el-button type="success" @click="openDialog()">+ 新增轮播图</el-button>
      </template>

      <el-table :data="list" v-loading="loading" stripe style="width: 100%">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column label="图片" width="120">
          <template #default="{ row }">
            <el-image
              v-if="row.imageUrl"
              :src="assetUrl(row.imageUrl)"
              :preview-src-list="[assetUrl(row.imageUrl)]"
              fit="cover"
              style="width: 80px; height: 45px; border-radius: 4px"
            />
            <span v-else class="no-image">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="title" label="标题" min-width="150" show-overflow-tooltip />
        <el-table-column prop="linkUrl" label="跳转链接" min-width="200" show-overflow-tooltip />
        <el-table-column prop="position" label="位置" width="100">
          <template #default="{ row }">
            {{ positionMap[row.position] || row.position }}
          </template>
        </el-table-column>
        <el-table-column prop="sortOrder" label="排序" width="80" />
        <el-table-column prop="status" label="状态" width="90">
          <template #default="{ row }">
            <StatusTag :status="row.status" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="240">
          <template #default="{ row }">
            <el-button size="small" @click="openDialog(row)">编辑</el-button>
            <el-button
              size="small"
              :type="row.status === '启用' ? 'warning' : 'success'"
              @click="toggleStatus(row)"
            >
              {{ row.status === '启用' ? '禁用' : '启用' }}
            </el-button>
            <el-popconfirm title="确认删除此轮播图？" @confirm="handleDelete(row.id)">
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
    </PageCard>

    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑轮播图' : '新增轮播图'"
      :width="isMobile ? '92%' : '600px'"
      @close="resetForm"
    >
      <el-form :model="form" :rules="rules" ref="formRef" label-width="90px">
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" maxlength="100" show-word-limit />
        </el-form-item>
        <el-form-item label="图片" prop="imageUrl">
          <el-upload
            action="/api/admin/file/upload"
            list-type="picture-card"
            :headers="uploadHeaders"
            :on-success="handleUploadSuccess"
            :on-remove="handleUploadRemove"
            :file-list="fileList"
            accept="image/*"
            :limit="1"
          >
            <el-icon><Plus /></el-icon>
          </el-upload>
        </el-form-item>
        <el-form-item label="跳转链接" prop="linkUrl">
          <el-input v-model="form.linkUrl" placeholder="请输入跳转链接，可为空" />
        </el-form-item>
        <el-form-item label="位置" prop="position">
          <el-select v-model="form.position" style="width: 100%">
            <el-option label="首页" value="home" />
            <el-option label="H5端" value="h5" />
          </el-select>
        </el-form-item>
        <el-form-item label="排序号" prop="sortOrder">
          <el-input-number v-model="form.sortOrder" :min="0" :max="999" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio value="启用">启用</el-radio>
            <el-radio value="禁用">禁用</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="描述" prop="description">
          <el-input v-model="form.description" type="textarea" :rows="3" maxlength="255" show-word-limit />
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
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import PageCard from '@/components/PageCard.vue'
import StatusTag from '@/components/StatusTag.vue'
import { getToken } from '@/utils/auth'
import { useMobile } from '@/composables/useMobile'
import { assetUrl } from '@/utils/assetUrl'
import {
  getBannerListApi,
  addBannerApi,
  updateBannerApi,
  updateBannerStatusApi,
  deleteBannerApi
} from '@/api/banner'

const { isMobile } = useMobile()

const loading = ref(false)
const list = ref([])
const page = ref(1)
const size = ref(10)
const total = ref(0)

const searchForm = reactive({
  status: '',
  position: ''
})

const positionMap = {
  home: '首页',
  h5: 'H5端'
}

const uploadHeaders = computed(() => ({ Authorization: `Bearer ${getToken()}` }))

const fetchList = async () => {
  loading.value = true
  try {
    const params = { page: page.value, size: size.value }
    if (searchForm.status) params.status = searchForm.status
    if (searchForm.position) params.position = searchForm.position
    const res = await getBannerListApi(params)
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
const fileList = ref([])

const form = reactive({
  title: '',
  imageUrl: '',
  linkUrl: '',
  position: 'home',
  sortOrder: 0,
  status: '启用',
  description: ''
})

const rules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  imageUrl: [{ required: true, message: '请上传图片', trigger: 'change' }],
  position: [{ required: true, message: '请选择位置', trigger: 'change' }]
}

const openDialog = (row) => {
  if (row) {
    isEdit.value = true
    editId.value = row.id
    Object.assign(form, {
      title: row.title || '',
      imageUrl: row.imageUrl || '',
      linkUrl: row.linkUrl || '',
      position: row.position || 'home',
      sortOrder: row.sortOrder ?? 0,
      status: row.status || '启用',
      description: row.description || ''
    })
    if (row.imageUrl) {
      fileList.value = [{ url: row.imageUrl, name: '图片' }]
    }
  } else {
    isEdit.value = false
    editId.value = null
    resetForm()
  }
  dialogVisible.value = true
}

const resetForm = () => {
  Object.assign(form, {
    title: '',
    imageUrl: '',
    linkUrl: '',
    position: 'home',
    sortOrder: 0,
    status: '启用',
    description: ''
  })
  fileList.value = []
}

const handleUploadSuccess = (res) => {
  if (res.code === 200) {
    form.imageUrl = res.data
  }
}

const handleUploadRemove = () => {
  form.imageUrl = ''
}

const handleSubmit = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    submitting.value = true
    try {
      const dto = { ...form }
      if (isEdit.value) {
        await updateBannerApi(editId.value, dto)
        ElMessage.success('更新成功')
      } else {
        await addBannerApi(dto)
        ElMessage.success('新增成功')
      }
      dialogVisible.value = false
      fetchList()
    } catch (e) {
      ElMessage.error(e?.message || '操作失败')
    } finally {
      submitting.value = false
    }
  })
}

const toggleStatus = async (row) => {
  const newStatus = row.status === '启用' ? '禁用' : '启用'
  try {
    await updateBannerStatusApi(row.id, newStatus)
    ElMessage.success('状态更新成功')
    fetchList()
  } catch (e) {
    ElMessage.error(e?.message || '操作失败')
  }
}

const handleDelete = async (id) => {
  try {
    await deleteBannerApi(id)
    ElMessage.success('删除成功')
    fetchList()
  } catch (e) {
    ElMessage.error('删除失败')
  }
}

onMounted(() => fetchList())
</script>

<style scoped>
.page-title {
  font-size: 20px;
  color: #303133;
  margin-bottom: 20px;
}
.search-form {
  margin: 0;
}
.pagination {
  margin-top: 20px;
  justify-content: flex-end;
}
.no-image {
  color: #c0c4cc;
}
@media (max-width: 768px) {
  .page-title {
    font-size: 17px;
    margin-bottom: 12px;
  }
  .search-form :deep(.el-form-item) {
    margin-bottom: 10px;
    display: block;
  }
  .search-form :deep(.el-form-item__content) {
    width: 100%;
  }
  .search-form :deep(.el-select) {
    width: 100% !important;
  }
  :deep(.el-dialog) {
    max-width: 92%;
  }
}
</style>
