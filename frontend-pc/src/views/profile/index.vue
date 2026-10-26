<template>
  <div class="page">
    <el-header class="pc-header">
      <div class="header-container">
        <h1 class="logo" @click="$router.push('/')">流浪动物救助领养平台</h1>
        <div class="header-menu">
          <el-button text @click="$router.push('/')">首页</el-button>
        </div>
      </div>
    </el-header>

    <el-main class="main-content">
      <!-- 用户信息卡片 -->
      <el-card class="profile-card" shadow="never">
        <template #header>
          <div class="profile-header">
            <el-avatar :size="64" :src="assetUrl(userStore.userInfo?.avatarUrl || '')">
              {{ (userStore.userInfo?.username || 'U')[0] }}
            </el-avatar>
            <div class="profile-info">
              <h2>{{ userStore.userInfo?.username || '未登录' }}</h2>
              <p>{{ userStore.userInfo?.email || '未填写邮箱' }}</p>
            </div>
          </div>
        </template>
        <el-descriptions :column="2" border>
          <el-descriptions-item label="用户名">{{ userStore.userInfo?.username || '-' }}</el-descriptions-item>
          <el-descriptions-item label="手机号">{{ userStore.userInfo?.phone || '-' }}</el-descriptions-item>
          <el-descriptions-item label="邮箱">{{ userStore.userInfo?.email || '-' }}</el-descriptions-item>
          <el-descriptions-item label="角色">
            <el-tag>{{ userStore.userInfo?.role || 'USER' }}</el-tag>
          </el-descriptions-item>
        </el-descriptions>
        <div class="profile-actions">
                    <el-button type="primary" @click="editVisible = true">编辑资料</el-button>
          <el-button type="primary" @click="$router.push('/profile/password')">修改密码</el-button>
          <el-button type="primary" @click="$router.push('/settings')">
            <el-icon><Setting /></el-icon>
            设置
          </el-button>
          <el-button type="danger" @click="handleLogout">退出登录</el-button>
        </div>
      </el-card>

      <!-- 我的申请 -->
      <el-card class="section-card" shadow="never">
        <template #header>
          <div class="section-header"><h3>我的领养申请</h3><el-button text type="primary" @click="fetchAdoptions">刷新</el-button></div>
        </template>
        <el-table v-if="adoptionList.length" :data="adoptionList" stripe>
          <el-table-column label="动物ID" prop="animalId" width="90" />
          <el-table-column label="姓名" prop="applicantName" width="100" />
          <el-table-column label="状态" width="110">
            <template #default="{ row }">
              <el-tag :type="adoptionStatusType(row.status)">{{ displayStatus(row.status) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="申请时间" prop="createTime" min-width="170" :formatter="formatTime" />
        <el-table-column label="回访结论" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.archiveResult" :type="row.archiveResult === '异常' ? 'danger' : (row.archiveResult === '一般' ? 'warning' : 'success')" size="small">
              {{ row.archiveResult }}
            </el-tag>
            <span v-else>—</span>
          </template>
        </el-table-column>
        <el-table-column label="意见/原因" min-width="180">
          <template #default="{ row }">
            <span v-if="row.status === '已拒绝'" style="color:#f56c6c">{{ row.visitNote || row.reviewComment || '—' }}</span>
            <span v-else-if="row.visitNote">{{ row.visitNote }}</span>
            <span v-else>—</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160">
          <template #default="{ row }">
            <el-button v-if="row.status === '家访通过'" size="small" type="primary" @click="signAgreement(row)">签署协议</el-button>
            <el-button v-else-if="row.status === '已接宠' || row.status === '回访中'" size="small" type="success" @click="openFollowUp(row)">回访反馈</el-button>
          </template>
        </el-table-column>
        </el-table>
        <el-empty v-else description="暂无申请记录" :image-size="80" />
      </el-card>

      <!-- 我的救助 -->
      <el-card class="section-card" shadow="never">
        <template #header>
          <div class="section-header"><h3>我的救助上报</h3><el-button text type="primary" @click="fetchRescues">刷新</el-button></div>
        </template>
        <el-table v-if="rescueList.length" :data="rescueList" stripe>
          <el-table-column label="位置" prop="location" width="160" />
          <el-table-column label="描述" prop="description" show-overflow-tooltip />
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="rescueStatusType(row.status)">{{ row.status }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="上报时间" prop="createTime" width="170" :formatter="formatTime" />
        </el-table>
        <el-empty v-else description="暂无救助记录" :image-size="80" />
      </el-card>
    </el-main>

    <!-- 编辑弹窗 -->
    <el-dialog v-model="editVisible" title="编辑个人信息" width="450px">
      <el-form :model="editForm" label-width="80px">
        <el-form-item label="头像">
          <el-upload
            class="avatar-uploader"
            :show-file-list="false"
            :before-upload="beforeAvatarUpload"
            :http-request="handleAvatarUpload"
            accept="image/*"
          >
            <el-avatar :size="80" :src="assetUrl(editForm.avatarUrl || '')">
              {{ (editForm.username || 'U')[0] }}
            </el-avatar>
            <template #tip>
              <div class="avatar-tip">点击上传头像，建议尺寸 200x200，支持 JPG/PNG 格式</div>
            </template>
          </el-upload>
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="editForm.phone" />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="editForm.email" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" @click="handleUpdate">保存</el-button>
      </template>
    </el-dialog>
  </div>

    <el-dialog v-model="followVisible" title="领养回访" width="520px">
      <div class="fu-history" v-if="followUps.length">
        <div v-for="f in followUps" :key="f.id" class="fu-item">
          <div class="fu-head">
            <el-tag size="small">{{ f.followType || '线上回访' }}</el-tag>
            <span class="fu-time">{{ formatDateTime(f.createTime) }}</span>
          </div>
          <p class="fu-note">{{ f.note }}</p>
        </div>
      </div>
      <el-divider content-position="left">填写新回访</el-divider>
      <el-select v-model="followType" style="width:48%;margin-right:4%">
        <el-option label="线上回访" value="线上回访" />
        <el-option label="电话回访" value="电话回访" />
        <el-option label="上门回访" value="上门回访" />
      </el-select>
      <el-select v-model="followResult" style="width:48%;margin-bottom:8px">
        <el-option label="良好" value="良好" />
        <el-option label="一般" value="一般" />
        <el-option label="异常" value="异常" />
      </el-select>
      <el-input v-model="followNote" type="textarea" :rows="4" placeholder="请填写宠物近况（饮食、健康、适应情况）" />
      <template #footer>
        <el-button @click="followVisible = false">关闭</el-button>
        <el-button type="primary" @click="submitFollowUp">提交本次回访</el-button>
      </template>
    </el-dialog>


    <AgreementSignDialog
      v-model:show="signVisible"
      :applicant-name="signRow?.applicantName"
      :submitting="signing"
      @confirm="onSigned"
    />

</template>

<script setup>
function goPortal() { window.location.href = '/portal/' }

import { ref, reactive, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Setting } from '@element-plus/icons-vue'
import request from '@/api/request'
import { uploadImage } from '@/api/file'
import { formatDateTime } from '@/utils/format'
import AgreementSignDialog from '@/components/AgreementSignDialog.vue'
import { assetUrl } from '@/utils/assetUrl'

const router = useRouter()
const userStore = useUserStore()
const editVisible = ref(false)

// 我的领养申请
const adoptionList = ref([])
// 我的救助上报
const rescueList = ref([])

function displayStatus(s) {
  return s === '家访通过' ? '待签约' : s
}

function adoptionStatusType(status) {
  if (status === '审核通过' || status === '已签署协议') return 'success'
  if (status === '已拒绝') return 'danger'
  return 'primary'
}

function rescueStatusType(status) {
  if (status === '已救助' || status === '已结案') return 'success'
  if (status === '无法处理') return 'danger'
  if (status === '处理中') return 'warning'
  return 'primary'
}

function formatTime(row, column, cellValue) {
  return formatDateTime(cellValue)
}

const signVisible = ref(false)
const signRow = ref(null)
const signing = ref(false)
const followVisible = ref(false)
const followRow = ref(null)
const followNote = ref('')
const followType = ref('线上回访')
const followResult = ref('良好')
const followUps = ref([])

function signAgreement(row) {
  signRow.value = row
  signVisible.value = true
}

async function onSigned(payload) {
  signing.value = true
  try {
    let signatureUrl = ''
    try {
      const blob = await (await fetch(payload.signature)).blob()
      const fd = new FormData()
      fd.append('file', blob, 'signature.png')
      const up = await request.post('/api/user/upload', fd)
      if (up.code === 200 && up.data) {
        signatureUrl = typeof up.data === 'string' ? up.data : (up.data.url || '')
      }
    } catch (e) {}
    const res = await request.post(`/api/adoption/${signRow.value.id}/sign`, {
      signature: signatureUrl,
      signedAt: payload.signedAt
    })
    if (res.code === 200) {
      ElMessage.success('协议签署成功')
      signVisible.value = false
      fetchAdoptions()
    }
  } catch (e) {
  } finally {
    signing.value = false
  }
}

async function openFollowUp(row) {
  followRow.value = row
  followNote.value = ''
  followType.value = '线上回访'
  followVisible.value = true
  try {
    const res = await request.get(`/api/adoption/${row.id}/follow-ups`)
    if (res.code === 200) followUps.value = res.data || []
  } catch (e) {
    followUps.value = []
  }
}

async function submitFollowUp() {
  if (!followNote.value.trim()) {
    ElMessage.warning('请填写回访内容')
    return
  }
  try {
    const res = await request.post(`/api/adoption/${followRow.value.id}/follow-up`, { note: followNote.value, followType: followType.value, result: followResult.value })
    if (res.code === 200) {
      ElMessage.success('回访已记录')
      const res2 = await request.get(`/api/adoption/${followRow.value.id}/follow-ups`)
      if (res2.code === 200) followUps.value = res2.data || []
      followNote.value = ''
      fetchAdoptions()
    }
  } catch (e) {}
}

async function fetchAdoptions() {
  try {
    const res = await request.get('/api/adoption/my', { params: { page: 1, size: 10 } })
    if (res.code === 200) {
      adoptionList.value = res.data.records || []
    }
  } catch (error) {
    ElMessage.error(error.message || '获取申请记录失败')
  }
}

async function fetchRescues() {
  try {
    const res = await request.get('/api/rescue/my', { params: { page: 1, size: 10 } })
    if (res.code === 200) {
      rescueList.value = res.data.records || []
    }
  } catch (error) {
    ElMessage.error(error.message || '获取救助记录失败')
  }
}

const editForm = reactive({
  avatarUrl: userStore.userInfo?.avatarUrl || '',
  username: userStore.userInfo?.username || '',
  phone: userStore.userInfo?.phone || '',
  email: userStore.userInfo?.email || ''
})

watch(editVisible, (val) => {
  if (val && userStore.userInfo) {
    editForm.avatarUrl = userStore.userInfo.avatarUrl || ''
    editForm.username = userStore.userInfo.username || ''
    editForm.phone = userStore.userInfo.phone || ''
    editForm.email = userStore.userInfo.email || ''
  }
})

function beforeAvatarUpload(file) {
  const isImage = file.type.startsWith('image/')
  const isLt2M = file.size / 1024 / 1024 < 2
  if (!isImage) {
    ElMessage.error('只能上传图片文件')
    return false
  }
  if (!isLt2M) {
    ElMessage.error('图片大小不能超过 2MB')
    return false
  }
  return true
}

async function handleAvatarUpload(options) {
  try {
    const res = await uploadImage(options.file)
    if (res.code === 200) {
      editForm.avatarUrl = res.data.url || res.data
      ElMessage.success('头像上传成功')
    }
  } catch (error) {
    ElMessage.error('头像上传失败')
  }
}

async function handleUpdate() {
  try {
    await userStore.updateUser({
      avatarUrl: editForm.avatarUrl,
      phone: editForm.phone,
      email: editForm.email
    })
    ElMessage.success('更新成功')
    editVisible.value = false
  } catch (error) {
    ElMessage.error(error.message || '更新失败')
  }
}

onMounted(() => {
  if (!userStore.userInfo) {
    userStore.fetchUserInfo()
  }
  fetchAdoptions()
  fetchRescues()
})

function handleLogout() {
  ElMessageBox.confirm('确定要退出登录吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    userStore.logout()
    goPortal()
  }).catch(() => {})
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
  justify-content: space-between;
  align-items: center;
  height: 100%;
}
.logo {
  font-size: 20px;
  cursor: pointer;
  color: #2f6b4f;
}
.header-menu {
  display: flex;
  align-items: center;
  gap: 8px;
}
.main-content {
  max-width: 900px;
  margin: 20px auto;
}
.profile-card, .section-card {
  margin-bottom: 20px;
}
.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.profile-header {
  display: flex;
  align-items: center;
  gap: 16px;
}
.profile-info h2 {
  margin-bottom: 4px;
}
.profile-info p {
  color: #909399;
  font-size: 14px;
}
.profile-actions {
  margin-top: 16px;
  display: flex;
  gap: 12px;
}
.avatar-uploader {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 8px;
}
.avatar-uploader :deep(.el-upload) {
  cursor: pointer;
}
.avatar-tip {
  color: #909399;
  font-size: 12px;
}

.page { background: var(--bg); min-height: 100vh; }
:deep(.el-card) {
  border: none;
  border-radius: var(--radius);
  box-shadow: var(--shadow);
}

.fu-history { max-height: 220px; overflow: auto; }
.fu-item { border: 1px solid #ebeef5; border-radius: 6px; padding: 8px 10px; margin-bottom: 8px; }
.fu-head { display: flex; justify-content: space-between; margin-bottom: 4px; }
.fu-time { font-size: 12px; color: #909399; }
.fu-note { margin: 0; font-size: 13px; color: #333; }
</style>