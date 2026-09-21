<template>
  <div class="profile-page">
    <el-row :gutter="20">
      <!-- 个人信息 -->
      <el-col :xs="24" :md="12">
        <PageCard title="个人信息">
          <el-form label-width="80px" class="profile-form">
            <el-form-item label="用户名">
              <el-input v-model="form.username" disabled />
            </el-form-item>
            <el-form-item label="角色">
              <el-tag :type="roleTagType">{{ roleText }}</el-tag>
            </el-form-item>
            <el-form-item label="邮箱">
              <el-input v-model="form.email" placeholder="请输入邮箱" />
            </el-form-item>
            <el-form-item label="手机号">
              <el-input v-model="form.phone" placeholder="请输入手机号" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="saving" @click="handleSave">保存修改</el-button>
            </el-form-item>
          </el-form>
        </PageCard>
      </el-col>

      <!-- 修改密码 -->
      <el-col :xs="24" :md="12">
        <PageCard title="修改密码">
          <el-form ref="passwordFormRef" :model="passwordForm" :rules="passwordRules" label-width="100px" class="password-form">
            <el-form-item label="原密码" prop="oldPassword">
              <el-input v-model="passwordForm.oldPassword" type="password" show-password placeholder="请输入原密码" />
            </el-form-item>
            <el-form-item label="新密码" prop="newPassword">
              <el-input v-model="passwordForm.newPassword" type="password" show-password placeholder="请输入新密码" />
            </el-form-item>
            <el-form-item label="确认密码" prop="confirmPassword">
              <el-input v-model="passwordForm.confirmPassword" type="password" show-password placeholder="请再次输入新密码" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="changingPwd" @click="handleChangePassword">修改密码</el-button>
            </el-form-item>
          </el-form>
        </PageCard>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import PageCard from '@/components/PageCard.vue'
import { getUserProfileApi, updateUserProfileApi, updateUserPasswordApi } from '@/api/user'

const userStore = useUserStore()
const saving = ref(false)
const changingPwd = ref(false)
const passwordFormRef = ref(null)

const form = reactive({
  username: '',
  email: '',
  phone: ''
})

const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const validateConfirmPassword = (rule, value, callback) => {
  if (value !== passwordForm.newPassword) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const passwordRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '密码长度不能少于6位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认新密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' }
  ]
}

const roleText = computed(() => {
  const role = userStore.userInfo?.role || localStorage.getItem('stray_animal_admin_role')
  const roleMap = {
    ADMIN: '管理员',
    SUPER_ADMIN: '超级管理员'
  }
  return roleMap[role] || role || '管理员'
})

const roleTagType = computed(() => {
  const role = userStore.userInfo?.role || localStorage.getItem('stray_animal_admin_role')
  return role === 'SUPER_ADMIN' ? 'danger' : 'primary'
})

async function fetchProfile() {
  try {
    const res = await getUserProfileApi()
    if (res.code === 200) {
      const data = res.data
      form.username = data.username || ''
      form.email = data.email || ''
      form.phone = data.phone || ''
      userStore.userInfo = data
    }
  } catch (e) {
    console.error('获取管理员信息失败:', e)
  }
}

async function handleSave() {
  saving.value = true
  try {
    const res = await updateUserProfileApi({
      email: form.email,
      phone: form.phone
    })
    if (res.code === 200) {
      ElMessage.success('保存成功')
      userStore.userInfo = { ...userStore.userInfo, email: form.email, phone: form.phone }
    }
  } catch (e) {
    console.error('保存失败:', e)
  } finally {
    saving.value = false
  }
}

async function handleChangePassword() {
  if (!passwordFormRef.value) return
  try {
    await passwordFormRef.value.validate()
  } catch {
    return
  }

  changingPwd.value = true
  try {
    const res = await updateUserPasswordApi({
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword
    })
    if (res.code === 200) {
      ElMessage.success('密码修改成功，请重新登录')
      // 清空表单
      passwordForm.oldPassword = ''
      passwordForm.newPassword = ''
      passwordForm.confirmPassword = ''
      // 延迟退出登录
      setTimeout(() => {
        userStore.logout()
        window.location.href = '/login'
      }, 1500)
    }
  } catch (e) {
    console.error('修改密码失败:', e)
  } finally {
    changingPwd.value = false
  }
}

onMounted(() => {
  if (userStore.userInfo) {
    form.username = userStore.userInfo.username || ''
    form.email = userStore.userInfo.email || ''
    form.phone = userStore.userInfo.phone || ''
  } else {
    fetchProfile()
  }
})
</script>

<style scoped>
.profile-page {
  max-width: 1000px;
}
.profile-form,
.password-form {
  max-width: 400px;
}
</style>
