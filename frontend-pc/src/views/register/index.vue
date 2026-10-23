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
          <h2>创建账号</h2>
        </template>
        <el-form :model="form" :rules="rules" ref="formRef" label-position="top">
          <el-form-item label="用户名" prop="username">
            <el-input v-model="form.username" placeholder="请输入用户名" />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input v-model="form.password" type="password" placeholder="请输入密码(至少6位)" show-password />
          </el-form-item>
          <el-form-item label="确认密码" prop="confirmPassword">
            <el-input v-model="form.confirmPassword" type="password" placeholder="请再次输入密码" show-password />
          </el-form-item>
          <el-form-item label="邮箱" prop="email">
            <el-input v-model="form.email" placeholder="请输入邮箱" />
          </el-form-item>
          <el-form-item label="邮箱验证码" prop="code">
            <div class="code-row">
              <el-input v-model="form.code" placeholder="请输入邮箱验证码" maxlength="6" />
              <el-button
                type="primary"
                plain
                :disabled="countdown > 0 || !form.email"
                @click="handleSendCode"
                class="code-btn"
              >
                {{ countdown > 0 ? `重新发送(${countdown}s)` : '获取验证码' }}
              </el-button>
            </div>
          </el-form-item>
          <el-form-item label="手机号" prop="phone">
            <el-input v-model="form.phone" placeholder="请输入手机号(选填)" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="loading" @click="handleRegister" style="width: 100%">
              注册
            </el-button>
          </el-form-item>
        </el-form>
        <p class="form-footer">已有账号？<router-link to="/login">立即登录</router-link></p>
      </el-card>
    </div>
  </div>
</template>

<script setup>
// 统一入口：登录/注册收敛到门户
import { onMounted as __portalOnMounted } from 'vue'
__portalOnMounted(() => {
  const portal = location.pathname.startsWith('/h5') ? '/portal/' : '/portal/'
  window.location.replace(portal)
})

import { ref, reactive, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { registerApi, sendCodeApi } from '@/api/auth'
import { ElMessage } from 'element-plus'

const router = useRouter()
const formRef = ref(null)
const loading = ref(false)
const countdown = ref(0)
let countdownTimer = null

const form = reactive({
  username: '',
  password: '',
  confirmPassword: '',
  phone: '',
  code: '',
  email: ''
})

const validateConfirm = (rule, value, callback) => {
  if (value !== form.password) {
    callback(new Error('两次密码不一致'))
  } else {
    callback()
  }
}

const validateEmail = (rule, value, callback) => {
  if (!value) {
    callback(new Error('请输入邮箱'))
  } else if (!/^[\w.-]+@[\w.-]+\.\w+$/.test(value)) {
    callback(new Error('请输入正确的邮箱'))
  } else {
    callback()
  }
}

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码至少6位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认密码', trigger: 'blur' },
    { validator: validateConfirm, trigger: 'blur' }
  ],
  email: [{ required: true, validator: validateEmail, trigger: 'blur' }],
  code: [{ required: true, message: '请输入邮箱验证码', trigger: 'blur' }]
}

function startCountdown() {
  countdown.value = 60
  countdownTimer = setInterval(() => {
    countdown.value--
    if (countdown.value <= 0) {
      clearInterval(countdownTimer)
      countdownTimer = null
    }
  }, 1000)
}

// FE-7：组件卸载时清理倒计时定时器
onBeforeUnmount(() => {
  if (countdownTimer) {
    clearInterval(countdownTimer)
    countdownTimer = null
  }
})

async function handleSendCode() {
  // 先校验邮箱
  const valid = await formRef.value.validateField('email').catch(() => false)
  if (!valid) return
  try {
    const res = await sendCodeApi(form.email)
    if (res.code === 200) {
      ElMessage.success('验证码已发送至邮箱')
      startCountdown()
    }
  } catch (error) {
    console.error('发送验证码失败:', error)
  }
}

async function handleRegister() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    const res = await registerApi({
      username: form.username,
      password: form.password,
      phone: form.phone || undefined,
      code: form.code,
      email: form.email
    })
    if (res.code === 200) {
      ElMessage.success('注册成功，请登录')
      router.push('/login')
    }
  } catch (error) {
    console.error('注册失败:', error)
  } finally {
    loading.value = false
  }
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
.code-row {
  display: flex;
  gap: 10px;
  align-items: center;
}
.code-row .el-input {
  flex: 1;
}
.code-btn {
  flex-shrink: 0;
  width: 120px;
}
.form-footer {
  text-align: center;
  color: #909399;
  font-size: 14px;
}
.form-footer a {
  color: #2f6b4f;
}
</style>
