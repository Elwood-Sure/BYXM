<template>
  <div class="page">
    <el-header class="pc-header">
      <div class="header-container">
        <h1 class="logo" @click="$router.push('/')">流浪动物救助领养平台</h1>
      </div>
    </el-header>
    <div class="form-center">
      <el-card class="form-card">
        <template #header>
          <h2>用户登录</h2>
        </template>
        <el-form :model="form" :rules="rules" ref="formRef" label-position="top">
          <el-form-item label="用户名" prop="username">
            <el-input v-model="form.username" placeholder="请输入用户名" />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input v-model="form.password" type="password" placeholder="请输入密码" show-password />
          </el-form-item>
          <el-form-item label="验证码" prop="captchaCode">
            <div class="captcha-row">
              <el-input v-model="form.captchaCode" placeholder="请输入验证码" maxlength="4" />
              <img
                v-if="captcha.imageBase64"
                class="captcha-img"
                :src="captcha.imageBase64"
                alt="验证码"
                title="点击刷新"
                @click="refreshCaptcha"
              />
              <span v-else class="captcha-img captcha-placeholder" @click="refreshCaptcha">点击加载</span>
            </div>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="loading" @click="handleLogin" style="width: 100%">
              登录
            </el-button>
          </el-form-item>
        </el-form>
        <div class="form-links">
          <router-link to="/forget-password" class="forget-link">忘记密码？</router-link>
        </div>
        <p class="form-footer">还没有账号？<router-link to="/register">立即注册</router-link></p>
      </el-card>
    </div>
  </div>
</template>

<script setup>
// 统一入口：登录/注册收敛到门户
import { onMounted as __portalOnMounted } from 'vue'
__portalOnMounted(() => { window.location.replace('/portal/') })

import { ref, reactive, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { getCaptchaApi } from '@/api/auth'
import { ElMessage } from 'element-plus'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const formRef = ref(null)
const loading = ref(false)

const form = reactive({
  username: '',
  password: '',
  captchaCode: ''
})

const captcha = reactive({
  uuid: '',
  imageBase64: ''
})

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
  captchaCode: [{ required: true, message: '请输入验证码', trigger: 'blur' }]
}

async function refreshCaptcha() {
  try {
    const res = await getCaptchaApi()
    if (res.code === 200) {
      captcha.uuid = res.data.uuid
      captcha.imageBase64 = res.data.imageBase64
    }
  } catch (error) {
    console.error('获取验证码失败:', error)
    ElMessage.error('验证码加载失败，请点击重试')
  }
}

async function handleLogin() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    await userStore.login({
      username: form.username,
      password: form.password,
      captchaKey: captcha.uuid,
      captchaCode: form.captchaCode
    })
    ElMessage.success('登录成功')
    const role = userStore.userInfo?.role || ''
    if (role === 'ADMIN' || role === 'SUPER_ADMIN') {
      // 同域：写入 admin 端 token key 后进入管理后台
      try {
        localStorage.setItem('stray_animal_token_admin', userStore.token)
      } catch (e) {
        // ignore
      }
      const adminUrl = import.meta.env.DEV ? 'http://localhost:5175/' : '/admin/'
      window.location.href = import.meta.env.DEV
        ? `${adminUrl}?token=${encodeURIComponent(userStore.token)}`
        : adminUrl
      return
    }
    const redirect = route.query.redirect || '/'
    router.push(redirect)
  } catch (error) {
    ElMessage.error(error.message || '登录失败')
    // 登录失败自动刷新验证码
    refreshCaptcha()
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  refreshCaptcha()
})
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
  align-items: center;
  height: 100%;
}
.logo {
  font-size: 20px;
  cursor: pointer;
  color: #2f6b4f;
}
.form-center {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: calc(100vh - 60px);
  background: #f5f7fa;
}
.form-card {
  width: 420px;
}
.captcha-row {
  display: flex;
  gap: 10px;
  align-items: center;
}
.captcha-row .el-input {
  flex: 1;
}
.captcha-img {
  width: 110px;
  height: 40px;
  cursor: pointer;
  border-radius: 4px;
  border: 1px solid #dcdfe6;
  flex-shrink: 0;
}
.captcha-placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: #909399;
  background: #f5f7fa;
  cursor: pointer;
}
.form-links {
  display: flex;
  justify-content: flex-end;
  margin-bottom: 10px;
}
.forget-link {
  color: #909399;
  font-size: 14px;
  text-decoration: none;
}
.forget-link:hover {
  color: #2f6b4f;
}
.form-footer {
  text-align: center;
  color: #909399;
  font-size: 14px;
}
.form-footer a {
  color: #2f6b4f;
}

.login-container {
  background: var(--gradient-brand);
}
.login-card {
  border: none;
  border-radius: 18px;
  box-shadow: 0 16px 48px rgba(47,107,79,0.25);
}
.login-title { color: var(--brand); }

</style>
