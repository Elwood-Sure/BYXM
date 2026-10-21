<template>
  <div class="login-container">
    <div class="login-card">
      <h2 class="login-title">流浪动物救助领养平台</h2>
      <p class="login-subtitle">管理后台登录</p>
      <el-form :model="loginForm" :rules="rules" ref="formRef" label-width="0" class="login-form">
        <el-form-item prop="username">
          <el-input v-model="loginForm.username" placeholder="用户名" prefix-icon="User" size="large" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="loginForm.password" type="password" placeholder="密码" prefix-icon="Lock" size="large" show-password />
        </el-form-item>
        <el-form-item prop="captchaCode">
          <div class="captcha-row">
            <el-input v-model="loginForm.captchaCode" placeholder="验证码" prefix-icon="Key" size="large" @keyup.enter="handleLogin" />
            <img v-if="captchaImg" :src="captchaImg" class="captcha-img" title="点击刷新验证码" @click="loadCaptcha" />
            <span v-else class="captcha-img captcha-placeholder" @click="loadCaptcha">加载验证码</span>
          </div>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" size="large" class="login-btn" :loading="loading" @click="handleLogin">
            登 录
          </el-button>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { getCaptchaApi } from '@/api/admin'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const formRef = ref(null)
const loading = ref(false)
const captchaImg = ref('')

const loginForm = reactive({
  username: '',
  password: '',
  captchaKey: '',
  captchaCode: ''
})

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
  captchaCode: [{ required: true, message: '请输入验证码', trigger: 'blur' }]
}

// 加载图形验证码（SEC-2：登录强制校验验证码）
async function loadCaptcha() {
  try {
    const res = await getCaptchaApi()
    if (res.code === 200) {
      loginForm.captchaKey = res.data.uuid
      captchaImg.value = res.data.imageBase64
      loginForm.captchaCode = ''
    }
  } catch (e) {
    // 验证码加载失败不阻塞登录，后端会在缺少验证码时给出明确错误
  }
}

const handleLogin = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    loading.value = true
    try {
      const res = await userStore.login({
        username: loginForm.username,
        password: loginForm.password,
        captchaKey: loginForm.captchaKey,
        captchaCode: loginForm.captchaCode
      })
      if (res && res.code === 200) {
        ElMessage.success('登录成功')
        // 优先回到登录前的受保护页，否则进仪表盘
        const redirect = route.query.redirect
        router.push(typeof redirect === 'string' && redirect.startsWith('/admin') ? redirect : { name: 'Dashboard' })
      } else {
        ElMessage.error(res?.message || '登录失败')
        loadCaptcha()
      }
    } catch (e) {
      ElMessage.error(e?.response?.data?.message || e?.message || '登录失败，请检查用户名和密码')
      loadCaptcha()
    } finally {
      loading.value = false
    }
  })
}

onMounted(loadCaptcha)
</script>

<style scoped>
.login-container {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 100vh;
  background: linear-gradient(135deg, #1e4a36 0%, #2f6b4f 45%, #3a7d5e 100%);
}
.login-card {
  width: 90%;
  max-width: 420px;
  padding: 40px;
  background: #fff;
  border-radius: 16px;
  box-shadow: 0 16px 48px rgba(15, 35, 26, 0.35);
}
@media (max-width: 768px) {
  .login-container { padding: 16px; }
  .login-card {
    width: 100%;
    max-width: 100%;
    margin: 0;
    padding: 28px 20px;
  }
  .login-title { font-size: 20px; }
  .login-btn { width: 100%; }
  .captcha-img, .captcha-placeholder {
    height: 40px;
    min-width: 110px;
  }
}
.login-title {
  text-align: center;
  font-size: 22px;
  color: #2b3a33;
  margin-bottom: 8px;
}
.login-subtitle {
  text-align: center;
  font-size: 14px;
  color: #7b857d;
  margin-bottom: 30px;
}
.login-form {
  margin-top: 10px;
}
.captcha-row {
  display: flex;
  gap: 10px;
  width: 100%;
  align-items: center;
}
.captcha-row .el-input {
  flex: 1;
}
.captcha-img {
  width: 110px;
  height: 40px;
  border-radius: 6px;
  cursor: pointer;
  border: 1px solid #e5e9e3;
  flex-shrink: 0;
  object-fit: cover;
}
.captcha-placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: #7b857d;
  background: #eef2ee;
}
.login-btn {
  width: 100%;
}

.login-container {
  background: var(--gradient-brand);
}
.login-card {
  border-radius: 18px;
  box-shadow: 0 16px 48px rgba(47,107,79,0.25);
}
.login-title { color: var(--brand); }

</style>