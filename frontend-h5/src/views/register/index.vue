<template>
  <div class="page">
    <van-nav-bar title="注册" left-text="返回" left-arrow @click-left="$router.back()" placeholder />
    <div class="form-container">
      <h2 class="form-title">创建账号</h2>
      <van-form @submit="handleRegister">
        <van-cell-group inset>
          <van-field
            v-model="form.username"
            name="username"
            label="用户名"
            placeholder="请输入用户名"
            :rules="[{ required: true, message: '请输入用户名' }]"
          />
          <van-field
            v-model="form.password"
            type="password"
            name="password"
            label="密码"
            placeholder="请输入密码(至少6位)"
            :rules="[{ required: true, message: '请输入密码' }, { min: 6, message: '密码至少6位' }]"
          />
          <van-field
            v-model="form.confirmPassword"
            type="password"
            name="confirmPassword"
            label="确认密码"
            placeholder="请再次输入密码"
            :rules="[
              { required: true, message: '请确认密码' },
              { validator: validateConfirm, message: '两次密码不一致' }
            ]"
          />
          <van-field
            v-model="form.email"
            name="email"
            label="邮箱"
            placeholder="请输入邮箱"
            :rules="[
              { required: true, message: '请输入邮箱' },
              { pattern: /^[\w.-]+@[\w.-]+\.\w+$/, message: '请输入正确邮箱' }
            ]"
          />
          <van-field
            v-model="form.code"
            name="code"
            label="验证码"
            placeholder="请输入邮箱验证码"
            :rules="[{ required: true, message: '请输入验证码' }]"
          >
            <template #button>
              <van-button
                size="small"
                type="primary"
                :disabled="countdown > 0 || sending"
                :loading="sending"
                @click="handleSendCode"
              >
                {{ countdown > 0 ? `重新发送(${countdown}s)` : '获取验证码' }}
              </van-button>
            </template>
          </van-field>
          <van-field
            v-model="form.phone"
            name="phone"
            label="手机号"
            placeholder="请输入手机号(选填)"
            :rules="[{ pattern: /^1[3-9]\d{9}$/, message: '请输入正确手机号' }]"
          />
        </van-cell-group>
        <div style="margin: 16px;">
          <van-button round block type="primary" native-type="submit" :loading="loading">
            注册
          </van-button>
        </div>
        <div class="form-footer">
          <span>已有账号？</span>
          <router-link to="/login">立即登录</router-link>
        </div>
      </van-form>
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
import { showToast } from 'vant'

const router = useRouter()
const loading = ref(false)
const sending = ref(false)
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

function validateConfirm(val) {
  return val === form.password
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

onBeforeUnmount(() => {
  if (countdownTimer) {
    clearInterval(countdownTimer)
    countdownTimer = null
  }
})

async function handleSendCode() {
  if (!form.email) {
    showToast('请先输入邮箱')
    return
  }
  if (!/^[\w.-]+@[\w.-]+\.\w+$/.test(form.email)) {
    showToast('请输入正确的邮箱')
    return
  }
  sending.value = true
  try {
    const res = await sendCodeApi(form.email)
    if (res.code === 200) {
      showToast('验证码已发送至邮箱')
      startCountdown()
    }
  } catch (error) {
    console.error('发送验证码失败:', error)
  } finally {
    sending.value = false
  }
}

async function handleRegister() {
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
      showToast('注册成功，请登录')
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
.form-container {
  padding: 40px 16px 20px;
}
.form-title {
  text-align: center;
  font-size: 24px;
  margin-bottom: 30px;
  color: #323233;
}
.form-footer {
  text-align: center;
  font-size: 14px;
  color: #969799;
}
.form-footer a {
  color: #2f6b4f;
  margin-left: 4px;
}
</style>
