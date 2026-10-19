<template>
  <div class="settings-page">
    <h2 class="page-title">网站设置</h2>

    <!-- 基本信息 -->
    <PageCard title="基本信息" class="settings-card">
      <el-form :model="form" label-width="100px" class="settings-form">
        <el-form-item label="网站名称">
          <el-input v-model="form.site_name" placeholder="请输入网站名称" maxlength="50" show-word-limit />
        </el-form-item>
        <el-form-item label="网站描述">
          <el-input
            v-model="form.site_description"
            type="textarea"
            :rows="3"
            placeholder="请输入网站描述"
            maxlength="255"
            show-word-limit
          />
        </el-form-item>
        <el-form-item label="默认头像">
          <el-upload
            :action="uploadAction"
            list-type="picture-card"
            :headers="uploadHeaders"
            :on-success="handleAvatarUploadSuccess"
            :on-remove="handleAvatarUploadRemove"
            :file-list="avatarFileList"
            accept="image/*"
            :limit="1"
            class="avatar-uploader"
          >
            <el-icon><Plus /></el-icon>
          </el-upload>
          <div class="upload-tip">建议尺寸 200x200，支持 JPG、PNG 格式</div>
        </el-form-item>
        <el-form-item label="网站Logo">
          <el-upload
            :action="uploadAction"
            list-type="picture-card"
            :headers="uploadHeaders"
            :on-success="handleLogoUploadSuccess"
            :on-remove="handleLogoUploadRemove"
            :file-list="logoFileList"
            accept="image/*"
            :limit="1"
          >
            <el-icon><Plus /></el-icon>
          </el-upload>
          <div class="upload-tip">建议尺寸 200x200 透明底 PNG</div>
        </el-form-item>
        <el-form-item label="网站图标">
          <el-upload
            :action="uploadAction"
            list-type="picture-card"
            :headers="uploadHeaders"
            :on-success="handleFaviconUploadSuccess"
            :on-remove="handleFaviconUploadRemove"
            :file-list="faviconFileList"
            accept="image/*"
            :limit="1"
          >
            <el-icon><Plus /></el-icon>
          </el-upload>
          <div class="upload-tip">建议 32x32 或 64x64 PNG（favicon）</div>
        </el-form-item>
      </el-form>
    </PageCard>

    <!-- 联系方式 -->
    <PageCard title="联系方式" class="settings-card">
      <el-form :model="form" label-width="100px" class="settings-form">
        <el-form-item label="联系电话">
          <el-input v-model="form.contact_phone" placeholder="请输入联系电话" />
        </el-form-item>
        <el-form-item label="联系邮箱">
          <el-input v-model="form.contact_email" placeholder="请输入联系邮箱" />
        </el-form-item>
        <el-form-item label="平台地址">
          <el-input v-model="form.address" placeholder="请输入平台地址" />
        </el-form-item>
        <el-form-item label="ICP备案号">
          <el-input v-model="form.icp" placeholder="请输入ICP备案号" />
        </el-form-item>
      </el-form>
    </PageCard>

    <!-- 功能设置 -->
    <PageCard title="功能设置" class="settings-card">
      <el-form :model="form" label-width="100px" class="settings-form">
        <el-form-item label="开放注册">
          <el-switch v-model="form.enable_register" active-text="开启" inactive-text="关闭" />
        </el-form-item>
        <el-form-item label="领养须知">
          <el-input
            v-model="form.adoption_notice"
            type="textarea"
            :rows="6"
            placeholder="请输入领养须知内容"
            maxlength="2000"
            show-word-limit
          />
        </el-form-item>
        <el-form-item label="救助须知">
          <el-input
            v-model="form.rescue_notice"
            type="textarea"
            :rows="6"
            placeholder="请输入救助须知内容"
            maxlength="2000"
            show-word-limit
          />
        </el-form-item>
      </el-form>
    </PageCard>

    <!-- 保存按钮 -->
    <div class="save-bar">
      <el-button type="primary" :loading="saving" size="large" @click="handleSave">保存设置</el-button>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import PageCard from '@/components/PageCard.vue'
import { getToken } from '@/utils/auth'
import { getConfigListApi, batchUpdateConfigApi } from '@/api/systemConfig'

const loading = ref(false)
const saving = ref(false)
const avatarFileList = ref([])
const logoFileList = ref([])
const faviconFileList = ref([])
const uploadAction = `${import.meta.env.VITE_API_BASE_URL || ''}/api/admin/file/upload`

const form = reactive({
  site_name: '',
  site_description: '',
  default_avatar: '',
  site_logo: '',
  site_favicon: '',
  contact_phone: '',
  contact_email: '',
  address: '',
  icp: '',
  enable_register: false,
  adoption_notice: '',
  rescue_notice: ''
})

const uploadHeaders = computed(() => ({ Authorization: `Bearer ${getToken()}` }))

const fetchConfig = async () => {
  loading.value = true
  try {
    const res = await getConfigListApi()
    if (res.code === 200) {
      // 后端 /api/admin/config/list 返回 SystemConfig 数组，转为 key->value Map（BL-1/DC-3）
      const list = Array.isArray(res.data) ? res.data : []
      const data = {}
      list.forEach((item) => {
        if (item && item.configKey) {
          data[item.configKey] = item.configValue
        }
      })
      form.site_name = data.site_name || ''
      form.site_description = data.site_description || ''
      form.default_avatar = data.default_avatar || ''
      form.site_logo = data.site_logo || ''
      form.site_favicon = data.site_favicon || ''
      form.contact_phone = data.contact_phone || ''
      form.contact_email = data.contact_email || ''
      form.address = data.address || ''
      form.icp = data.icp || ''
      form.enable_register = data.enable_register === 'true' || data.enable_register === true
      form.adoption_notice = data.adoption_notice || ''
      form.rescue_notice = data.rescue_notice || ''

      if (form.default_avatar) {
        avatarFileList.value = [{ url: form.default_avatar, name: '默认头像' }]
      }
      if (form.site_logo) {
        logoFileList.value = [{ url: form.site_logo, name: '网站Logo' }]
      }
      if (form.site_favicon) {
        faviconFileList.value = [{ url: form.site_favicon, name: '网站图标' }]
      }
    }
  } catch (e) {
  } finally {
    loading.value = false
  }
}

const handleAvatarUploadSuccess = (res) => {
  if (res.code === 200) {
    form.default_avatar = res.data?.url || res.data
  }
}

const handleAvatarUploadRemove = () => {
  form.default_avatar = ''
}

const handleLogoUploadSuccess = (res) => {
  if (res.code === 200) {
    form.site_logo = res.data?.url || res.data
  }
}

const handleLogoUploadRemove = () => {
  form.site_logo = ''
}

const handleFaviconUploadSuccess = (res) => {
  if (res.code === 200) {
    form.site_favicon = res.data?.url || res.data
  }
}

const handleFaviconUploadRemove = () => {
  form.site_favicon = ''
}

const handleSave = async () => {
  saving.value = true
  try {
    const configs = {
      site_name: form.site_name,
      site_description: form.site_description,
      default_avatar: form.default_avatar,
      site_logo: form.site_logo,
      site_favicon: form.site_favicon,
      contact_phone: form.contact_phone,
      contact_email: form.contact_email,
      address: form.address,
      icp: form.icp,
      enable_register: String(form.enable_register),
      adoption_notice: form.adoption_notice,
      rescue_notice: form.rescue_notice
    }
    const res = await batchUpdateConfigApi(configs)
    if (res.code === 200) {
      ElMessage.success('保存成功')
    }
  } catch (e) {
  } finally {
    saving.value = false
  }
}

onMounted(() => fetchConfig())
</script>

<style scoped>
.page-title {
  font-size: 20px;
  color: #303133;
  margin-bottom: 20px;
}
.settings-card {
  margin-bottom: 20px;
}
.settings-form {
  max-width: 600px;
}
.upload-tip {
  font-size: 12px;
  color: #909399;
  margin-top: 8px;
}
.save-bar {
  text-align: center;
  padding: 20px 0;
}
@media (max-width: 768px) {
  .page-title {
    font-size: 17px;
    margin-bottom: 12px;
  }
  .settings-card {
    margin-bottom: 12px;
  }
  .settings-form :deep(.el-form-item) {
    margin-bottom: 18px;
  }
  .settings-form :deep(.el-form-item__label) {
    width: 80px !important;
  }
}
</style>
