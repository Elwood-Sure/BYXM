<template>
  <div class="page">
    <van-nav-bar title="忘记密码" left-text="返回" left-arrow @click-left="$router.back()" placeholder />
    <div class="form-container">
      <h2 class="form-title">重置密码</h2>
      <van-form @submit="handleReset">
        <van-cell-group inset>
          <van-field
            v-model="form.email"
            name="email"
            label="邮箱"
            placeholder="请输入注册邮箱"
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
            v-model="form.password"
            :type="passwordVisible ? 'text' : 'password'"
            name="password"
            label="新密码"
            placeholder="请输入新密码(6-20位)"
            :rules="[
              { required: true, message: '请输入新密码' },
              { min: 6, max: 20, message: '密码长度为6-20位' }
            ]"
          >
            <template #right-icon>
              <van-icon
                :name="passwordVisible ? 'eye-o' : 'eye'"
                @click="passwordVisible = !passwordVisible"
              />
            </template>
          </van-field>
          <van-field
            v-model="form.confirmPassword"
            :type="confirmPasswordVisible ? 'text' : 'password'"
            name="confirmPassword"
            label="确认密码"
            placeholder="请再次输入新密码"
            :rules="[
              { required: true, message: '请确认新密码' },
              { validator: validateConfirm, message: '两次密码不一致' }
            ]"
          >
            <template #right-icon>
              <van-icon
                :name="confirmPasswordVisible ? 'eye-o' : 'eye'"
                @click="confirmPasswordVisible = !confirmPasswordVisible"
              />
            </template>
          </van-field>
        </van-cell-group>
        <div style="margin: 16px;">
          <van-button round block type="primary" native-type="submit" :loading="loading">
            重置密码
          </van-button>
        </div>
      </van-form>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { sendCodeApi, forgetPasswordApi } from '@/api/auth'
import { showToast } from 'vant'

const router = useRouter()
const loading = ref(false)
const sending = ref(false)
const countdown = ref(0)
const passwordVisible = ref(false)
const confirmPasswordVisible = ref(false)
let countdownTimer = null

const form = reactive({
  email: '',
  code: '',
  password: '',
  confirmPassword: ''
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

async function handleReset() {
  loading.value = true
  try {
    const res = await forgetPasswordApi({
      email: form.email,
      code: form.code,
      newPassword: form.password
    })
    if (res.code === 200) {
      showToast('密码重置成功，请重新登录')
      setTimeout(() => {
        router.replace('/login')
      }, 1500)
    }
  } catch (error) {
    showToast(error.message || '重置失败')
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
</style>
