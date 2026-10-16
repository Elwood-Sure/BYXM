<template>
  <div class="user-management">
    <h2 class="page-title">用户管理</h2>

    <el-card shadow="never" class="search-card">
      <SearchForm :form="searchForm" @search="handleSearch" @reset="handleReset">
        <el-form-item label="关键词">
          <el-input v-model="searchForm.keyword" placeholder="用户名/手机号" clearable style="width:200px" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="searchForm.status" placeholder="全部" clearable style="width:140px">
            <el-option label="正常" value="正常" />
            <el-option label="禁用" value="禁用" />
          </el-select>
        </el-form-item>
        <el-form-item label="角色">
          <el-select v-model="searchForm.role" placeholder="全部" clearable style="width:140px">
            <el-option label="普通用户" value="USER" />
            <el-option label="管理员" value="ADMIN" />
            <el-option label="超级管理员" value="SUPER_ADMIN" />
          </el-select>
        </el-form-item>
      </SearchForm>
    </el-card>

    <el-card shadow="never">
      <div class="table-header">
        <div class="header-left">
          <el-button v-if="isSuperAdmin" type="primary" @click="openAddAdminDialog">+ 新增管理员</el-button>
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
              <el-option label="批量启用" value="正常" />
              <el-option label="批量禁用" value="禁用" />
            </el-select>
            <el-button v-if="isSuperAdmin" type="danger" @click="handleBatchDelete">批量删除</el-button>
            <el-button text @click="clearSelection">取消选择</el-button>
          </div>
        </div>
      </el-alert>

      <el-table :data="list" v-loading="loading" stripe style="width:100%"
        ref="tableRef" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="50" :selectable="checkSelectable" />
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="username" label="用户名" width="150" />
        <el-table-column prop="phone" label="手机号" width="130" />
        <el-table-column prop="email" label="邮箱" min-width="180" />
        <el-table-column prop="role" label="角色" width="120">
          <template #default="{ row }">
            <el-tag :type="roleType(row.role)">{{ row.role }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === '正常' ? 'success' : 'danger'">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="lastLoginTime" label="最后登录" width="170" />
        <el-table-column prop="createTime" label="注册时间" width="170" />
        <el-table-column label="操作" width="280">
          <template #default="{ row }">
            <el-button v-if="row.role !== 'SUPER_ADMIN'" size="small"
              :type="row.status === '正常' ? 'warning' : 'success'"
              @click="toggleStatus(row)">
              {{ row.status === '正常' ? '禁用' : '启用' }}
            </el-button>
            <el-button v-if="isSuperAdmin" size="small" type="primary" @click="openResetPasswordDialog(row)">重置密码</el-button>
            <el-popconfirm :title="'确认删除用户 ' + row.username + '？'" @confirm="handleDelete(row.id)">
              <template #reference>
                <el-button size="small" type="danger">删除</el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="page" v-model:page-size="size" :total="total"
        :page-sizes="[10, 20, 50]"
        :layout="isMobile ? 'prev, pager, next' : 'total, sizes, prev, pager, next, jumper'"
        :small="isMobile"
        @change="fetchList" class="pagination"
      />
    </el-card>

    <!-- 新增管理员对话框 -->
    <el-dialog v-model="addAdminVisible" title="新增管理员" :width="isMobile ? '92%' : '500px'" @close="resetAdminForm">
      <el-form :model="adminForm" :rules="adminRules" ref="adminFormRef" label-width="90px">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="adminForm.username" placeholder="请输入用户名" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="adminForm.password" type="password" placeholder="请输入密码" show-password />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="adminForm.phone" placeholder="请输入手机号" />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="adminForm.email" placeholder="请输入邮箱" />
        </el-form-item>
        <el-form-item label="角色" prop="role">
          <el-select v-model="adminForm.role" style="width:100%">
            <el-option label="管理员" value="ADMIN" />
            <el-option label="超级管理员" value="SUPER_ADMIN" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="addAdminVisible = false">取消</el-button>
        <el-button type="primary" :loading="addAdminLoading" @click="submitAddAdmin">确认</el-button>
      </template>
    </el-dialog>

    <!-- 重置密码对话框 -->
    <el-dialog v-model="resetPasswordVisible" title="重置密码" :width="isMobile ? '92%' : '420px'">
      <el-form :model="resetForm" :rules="resetRules" ref="resetFormRef" label-width="100px">
        <el-form-item label="用户名">
          <span>{{ resetTarget?.username }}</span>
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input v-model="resetForm.newPassword" type="password" placeholder="请输入新密码" show-password />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input v-model="resetForm.confirmPassword" type="password" placeholder="请再次输入新密码" show-password />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="resetPasswordVisible = false">取消</el-button>
        <el-button type="primary" :loading="resetLoading" @click="submitResetPassword">确认</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Download } from '@element-plus/icons-vue'
import { getUserListApi, updateUserStatusApi, deleteUserApi, addAdminApi, resetPasswordApi, batchUpdateUserStatusApi, batchRemoveUsersApi, exportUsersApi } from '@/api/user'
import { useMobile } from '@/composables/useMobile'
import { useUserStore } from '@/stores/user'
import { downloadBlob } from '@/utils/download'
import SearchForm from '@/components/SearchForm.vue'

const { isMobile } = useMobile()
const userStore = useUserStore()

const isSuperAdmin = computed(() => userStore.role === 'SUPER_ADMIN')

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

const checkSelectable = (row) => {
  // 超级管理员不可被选中操作
  return row.role !== 'SUPER_ADMIN'
}

const searchForm = reactive({
  keyword: '',
  status: '',
  role: ''
})

const fetchList = async () => {
  loading.value = true
  try {
    const params = { page: page.value, size: size.value }
    if (searchForm.keyword) params.keyword = searchForm.keyword
    if (searchForm.status) params.status = searchForm.status
    if (searchForm.role) params.role = searchForm.role
    const res = await getUserListApi(params)
    if (res.code === 200) {
      list.value = res.data.records
      total.value = res.data.total
    }
  } catch (e) {
    ElMessage.error('获取用户列表失败')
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
  searchForm.role = ''
  page.value = 1
  fetchList()
}

const roleType = (role) => {
  const map = { 'SUPER_ADMIN': 'danger', 'ADMIN': 'warning', 'USER': 'info' }
  return map[role] || 'info'
}

const toggleStatus = async (row) => {
  const newStatus = row.status === '正常' ? '禁用' : '正常'
  try {
    await updateUserStatusApi(row.id, newStatus)
    ElMessage.success('状态更新成功')
    fetchList()
  } catch (e) {
    ElMessage.error(e?.message || '操作失败')
  }
}

const handleDelete = async (id) => {
  try {
    await deleteUserApi(id)
    ElMessage.success('删除成功')
    fetchList()
  } catch (e) {
    ElMessage.error('删除失败')
  }
}

// ---------- 批量操作 ----------
const handleBatchStatus = (status) => {
  const ids = selectedRows.value.map(r => r.id)
  if (ids.length === 0) return
  const actionText = status === '正常' ? '启用' : '禁用'
  ElMessageBox.confirm(`确认批量${actionText}选中的 ${ids.length} 个用户？`, '批量状态变更确认')
    .then(async () => {
      try {
        await batchUpdateUserStatusApi(ids, status)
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

const handleBatchDelete = () => {
  const ids = selectedRows.value.map(r => r.id)
  if (ids.length === 0) return
  ElMessageBox.confirm(`确认删除选中的 ${ids.length} 个用户？此操作不可恢复`, '批量删除确认', { type: 'warning' })
    .then(async () => {
      try {
        await batchRemoveUsersApi(ids)
        ElMessage.success('批量删除成功')
        clearSelection()
        fetchList()
      } catch (e) {
        ElMessage.error(e?.message || '批量删除失败')
      }
    })
    .catch(() => {})
}

// ---------- 新增管理员 ----------
const addAdminVisible = ref(false)
const addAdminLoading = ref(false)
const adminFormRef = ref(null)
const adminForm = reactive({
  username: '',
  password: '',
  phone: '',
  email: '',
  role: 'ADMIN'
})

const adminRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码长度不少于6位', trigger: 'blur' }],
  role: [{ required: true, message: '请选择角色', trigger: 'change' }]
}

const openAddAdminDialog = () => {
  resetAdminForm()
  addAdminVisible.value = true
}

const resetAdminForm = () => {
  adminForm.username = ''
  adminForm.password = ''
  adminForm.phone = ''
  adminForm.email = ''
  adminForm.role = 'ADMIN'
  adminFormRef.value?.clearValidate()
}

const submitAddAdmin = async () => {
  if (!adminFormRef.value) return
  await adminFormRef.value.validate(async (valid) => {
    if (!valid) return
    addAdminLoading.value = true
    try {
      await addAdminApi({ ...adminForm })
      ElMessage.success('新增管理员成功')
      addAdminVisible.value = false
      fetchList()
    } catch (e) {
      ElMessage.error(e?.message || '新增失败')
    } finally {
      addAdminLoading.value = false
    }
  })
}

// ---------- 重置密码 ----------
const resetPasswordVisible = ref(false)
const resetLoading = ref(false)
const resetFormRef = ref(null)
const resetTarget = ref(null)
const resetForm = reactive({
  newPassword: '',
  confirmPassword: ''
})

const validateConfirmPassword = (rule, value, callback) => {
  if (value !== resetForm.newPassword) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const resetRules = {
  newPassword: [{ required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '密码长度不少于6位', trigger: 'blur' }],
  confirmPassword: [{ required: true, message: '请再次输入新密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' }]
}

const openResetPasswordDialog = (row) => {
  resetTarget.value = row
  resetForm.newPassword = ''
  resetForm.confirmPassword = ''
  resetPasswordVisible.value = true
  resetFormRef.value?.clearValidate()
}

const submitResetPassword = async () => {
  if (!resetFormRef.value) return
  await resetFormRef.value.validate(async (valid) => {
    if (!valid) return
    resetLoading.value = true
    try {
      await resetPasswordApi(resetTarget.value.id, resetForm.newPassword)
      ElMessage.success('密码重置成功')
      resetPasswordVisible.value = false
    } catch (e) {
      ElMessage.error(e?.message || '重置失败')
    } finally {
      resetLoading.value = false
    }
  })
}

// ---------- 导出 ----------
const buildExportParams = () => {
  const params = {}
  if (searchForm.keyword) params.keyword = searchForm.keyword
  if (searchForm.status) params.status = searchForm.status
  if (searchForm.role) params.role = searchForm.role
  return params
}

const handleExport = () => {
  ElMessageBox.confirm('确定导出当前筛选条件下的数据吗？', '导出确认')
    .then(async () => {
      exportLoading.value = true
      try {
        const params = buildExportParams()
        const res = await exportUsersApi(params)
        const timestamp = new Date().getTime()
        downloadBlob(res.data, `用户列表_${timestamp}.xlsx`)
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
}
</style>
