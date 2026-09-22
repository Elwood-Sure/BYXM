<template>
  <div class="page">
    <van-nav-bar title="编辑个人信息" left-text="返回" left-arrow @click-left="$router.back()" placeholder />

    <div class="form-container">
      <van-form @submit="handleSave">
        <!-- 头像上传 -->
        <van-cell-group inset class="avatar-group">
          <van-cell title="头像">
            <template #right-icon>
              <van-uploader
                v-model="fileList"
                :max-count="1"
                :after-read="afterRead"
                :before-read="beforeRead"
                accept="image/*"
              >
                <van-image
                  v-if="form.avatarUrl"
                  :src="assetUrl(form.avatarUrl)"
                  round
                  width="48"
                  height="48"
                  fit="cover"
                />
                <van-icon v-else name="photograph" class="avatar-upload-icon" />
              </van-uploader>
            </template>
          </van-cell>
        </van-cell-group>

        <van-cell-group inset>
          <van-field
            v-model="form.username"
            name="username"
            label="用户名"
            :disabled="true"
          />
          <van-field
            v-model="form.phone"
            name="phone"
            label="手机号"
            placeholder="请输入手机号"
            :rules="[{ required: true, pattern: /^1[3-9]\d{9}$/, message: '请输入正确手机号' }]"
          />
          <van-field
            v-model="form.email"
            name="email"
            label="邮箱"
            placeholder="请输入邮箱(选填)"
          />
        </van-cell-group>
        <div style="margin: 16px;">
          <van-button
            round
            block
            type="primary"
            native-type="submit"
            :loading="loading"
          >
            保存
          </van-button>
        </div>
      </van-form>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { showToast } from 'vant'
import { useUserStore } from '@/stores/user'
import { useRouter } from 'vue-router'
import { uploadImage } from '@/api/file'
import { assetUrl } from '@/utils/assetUrl'

const userStore = useUserStore()
const router = useRouter()
const loading = ref(false)
const fileList = ref([])

const form = reactive({
  username: '',
  phone: '',
  email: '',
  avatarUrl: ''
})

function beforeRead(file) {
  if (file.type !== 'image/jpeg' && file.type !== 'image/png' && file.type !== 'image/gif') {
    showToast('请上传图片格式文件')
    return false
  }
  if (file.size / 1024 / 1024 > 5) {
    showToast('图片大小不能超过 5MB')
    return false
  }
  return true
}

async function afterRead(file) {
  const targetFile = Array.isArray(file) ? file[0] : file
  targetFile.status = 'uploading'
  targetFile.message = '上传中...'
  try {
    const res = await uploadImage(targetFile.file)
    if (res.code === 200) {
      const url = res.data?.url || res.data
      form.avatarUrl = url
      targetFile.status = 'done'
      targetFile.message = ''
      targetFile.url = url
    } else {
      targetFile.status = 'failed'
      targetFile.message = '上传失败'
    }
  } catch (error) {
    targetFile.status = 'failed'
    targetFile.message = '上传失败'
    showToast(error.message || '上传失败')
  }
}

async function handleSave() {
  loading.value = true
  try {
    const updateData = {
      phone: form.phone,
      email: form.email
    }
    if (form.avatarUrl) {
      updateData.avatarUrl = form.avatarUrl
    }
    const res = await userStore.updateUser(updateData)
    if (res.code === 200) {
      showToast('保存成功')
      router.back()
    }
  } catch (error) {
    showToast(error.message || '保存失败')
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  if (!userStore.userInfo) {
    await userStore.fetchUserInfo()
  }
  const info = userStore.userInfo || {}
  form.username = info.username || ''
  form.phone = info.phone || ''
  form.email = info.email || ''
  form.avatarUrl = info.avatarUrl || ''
  if (form.avatarUrl) {
    fileList.value = [{ url: form.avatarUrl, isImage: true }]
  }
})
</script>

<style scoped>
.form-container {
  padding: 20px 0;
}
.avatar-group {
  margin-bottom: 12px;
}
.avatar-upload-icon {
  font-size: 24px;
  color: #969799;
}
</style>
