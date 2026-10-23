<template>
  <div class="page">
    <van-nav-bar title="登录" left-text="返回" left-arrow @click-left="$router.back()" placeholder />
    <div class="form-container">
      <h2 class="form-title">欢迎登录</h2>
      <van-form @submit="handleLogin">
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
            placeholder="请输入密码"
            :rules="[{ required: true, message: '请输入密码' }]"
          />
          <van-field
            v-model="form.captchaCode"
            name="captchaCode"
            label="验证码"
            placeholder="请输入验证码"
            :rules="[{ required: true, message: '请输入验证码' }]"
          >
            <template #button>
              <img
                v-if="captchaImg"
                :src="captchaImg"
                class="captcha-img"
                alt="验证码"
                @click="refreshCaptcha"
              />
              <span v-else class="captcha-img captcha-placeholder" @click="refreshCaptcha">点击加载</span>
            </template>
          </van-field>
        </van-cell-group>
        <div style="margin: 16px;">
          <van-button round block type="primary" native-type="submit" :loading="loading">
            登录
          </van-button>
        </div>
        <div class="form-footer">
          <span>还没有账号？</span>
          <router-link to="/register">立即注册</router-link>
        </div>
        <div class="forget-password">
          <router-link to="/forget-password">忘记密码？</router-link>
        </div>
      </van-form>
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
import { showToast } from 'vant'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const loading = ref(false)
const captchaImg = ref('')
const captchaKey = ref('')

const form = reactive({
  username: '',
  password: '',
  captchaCode: ''
})

async function getCaptcha() {
  try {
    const res = await getCaptchaApi()
    if (res.code === 200) {
      captchaKey.value = res.data.uuid
      captchaImg.value = res.data.imageBase64
    }
  } catch (error) {
    console.error('获取验证码失败:', error)
    showToast('验证码加载失败，请点击重试')
  }
}

function refreshCaptcha() {
  getCaptcha()
}

async function handleLogin() {
  loading.value = true
  try {
    await userStore.login({
      username: form.username,
      password: form.password,
      captchaKey: captchaKey.value,
      captchaCode: form.captchaCode
    })
    showToast('登录成功')
    const role = userStore.userInfo?.role || ''
    if (role === 'ADMIN' || role === 'SUPER_ADMIN') {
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
    showToast(error.message || '登录失败')
    // 登录失败时刷新验证码
    refreshCaptcha()
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  getCaptcha()
})
</script>

<style scoped>
.form-container {
  padding: 40px 16px 20px;
}
.form-title {
  text-align: center;
  font-size: 24px;
  margin-bottom: 30px;
  color: var(--fx-ink);
}
.form-footer {
  text-align: center;
  font-size: 14px;
  color: var(--fx-muted);
}
.form-footer a {
  color: var(--fx-primary);
  margin-left: 4px;
}
.forget-password {
  text-align: right;
  padding: 0 20px;
  margin-top: 12px;
  font-size: 14px;
}
.forget-password a {
  color: var(--fx-muted);
  text-decoration: none;
}
.captcha-img {
  height: 32px;
  cursor: pointer;
  border-radius: 4px;
}
.captcha-placeholder {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding: 0 10px;
  height: 32px;
  font-size: 12px;
  color: var(--fx-muted);
  background: var(--fx-primary-soft);
}

.page { background: var(--gradient-brand); min-height: 100vh; }
:deep(.van-cell-group), :deep(.van-form) {
  background: transparent;
}
.login-card, .form-container {
  background: var(--card);
  border-radius: 20px;
  margin: 16px;
  padding: 20px;
  box-shadow: 0 12px 32px rgba(0,0,0,0.12);
}

</style>
