<template>
  <div class="portal">
    <!-- 顶部品牌栏 -->
    <header class="portal-header">
      <div class="logo">🐾 流浪动物救助领养平台</div>
      <div class="device-tag">{{ isMobile ? '手机端' : '电脑端' }}</div>
    </header>

    <!-- 主区域 -->
    <main class="portal-main">
      <!-- 设备选择入口（可手动切换） -->
      <div class="entry-cards">
        <button class="entry-card mobile" :class="{ active: isMobile }" @click="chooseDevice('mobile')">
          <div class="entry-icon">📱</div>
          <div class="entry-name">手机端</div>
          <div class="entry-desc">浏览 · 领养 · 救助（移动适配）</div>
        </button>
        <button class="entry-card pc" :class="{ active: !isMobile }" @click="chooseDevice('pc')">
          <div class="entry-icon">💻</div>
          <div class="entry-name">电脑端</div>
          <div class="entry-desc">丰富信息 · 快捷操作（桌面体验）</div>
        </button>
      </div>

      <!-- 未登录：游客可先浏览 -->
      <div class="guest-actions">
        <button class="ghost-btn" @click="goBrowse">游客浏览{{ isMobile ? '手机版' : '电脑版' }}</button>
        <button class="ghost-btn admin-entry" @click="goAdminLogin">管理端登录</button>
      </div>

      <!-- 登录面板 -->
      <div class="login-panel">
        <h2>登录后按角色进入对应平台</h2>
        <div class="mode-tabs">
        <button type="button" class="mode-tab" :class="{ active: !isRegister }" @click="isRegister = false">登录</button>
        <button type="button" class="mode-tab" :class="{ active: isRegister }" @click="isRegister = true">注册</button>
      </div>
      <form class="login-form" @submit.prevent="isRegister ? handleRegister() : handleLogin()">
          <input v-model="username" class="field" placeholder="用户名" autocomplete="username" />
          <input v-model="password" type="password" class="field" :placeholder="isRegister ? '设置密码（至少6位）' : '密码'" :autocomplete="isRegister ? 'new-password' : 'current-password'" />
          <template v-if="isRegister">
            <input v-model="email" class="field" placeholder="邮箱（必填，用于验证码）" autocomplete="email" />
            <div class="captcha-row">
              <input v-model="emailCode" class="field captcha-input" placeholder="邮箱验证码" autocomplete="off" />
              <button type="button" class="ghost-btn send-code" :disabled="codeCooldown > 0" @click="sendEmailCode">
                {{ codeCooldown > 0 ? codeCooldown + 's' : '发送验证码' }}
              </button>
            </div>
          </template>
          <div class="captcha-row">
            <input v-model="captchaCode" class="field captcha-input" placeholder="图形验证码" autocomplete="off" />
            <img
              v-if="captchaImg"
              :src="captchaImg"
              class="captcha-img"
              title="点击刷新验证码"
              @click="loadCaptcha"
            />
            <span v-else class="captcha-img captcha-placeholder" @click="loadCaptcha">加载验证码</span>
          </div>
          <button type="submit" class="primary-btn" :disabled="loading">
            {{ loading ? (isRegister ? '注册中…' : '登录中…') : (isRegister ? '注册并进入' : '登录并进入') }}
          </button>
        </form>
        <p v-if="errorMsg" class="error">{{ errorMsg }}</p>
        <p v-if="noticeMsg" class="tip">{{ noticeMsg }}</p>
        <p class="tip" v-if="!isRegister">管理员登录 → 管理后台；普通用户 → {{ isMobile ? '手机端' : '电脑端' }}用户端。</p>
        <p class="tip" v-else>注册成功后自动登录并按角色进入对应端。</p>
      </div>
    </main>

    <footer class="portal-footer">流浪动物救助领养平台 · 统一入口</footer>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue'
import request from '@/api/request'
import { setToken } from '@/utils/auth'
import { redirectIfAdmin } from '@/utils/adminRedirect'

const H5_URL = import.meta.env.VITE_H5_URL
const PC_URL = import.meta.env.VITE_PC_URL
const ADMIN_URL = import.meta.env.VITE_ADMIN_URL

const isRegister = ref(false)
const username = ref('')
const email = ref('')
const emailCode = ref('')
const codeCooldown = ref(0)
const password = ref('')
const captchaCode = ref('')
const captchaImg = ref('')
const captchaKey = ref('')
const loading = ref(false)
const errorMsg = ref('')
const noticeMsg = ref('')
let cooldownTimer = null

async function loadCaptcha() {
  try {
    const res = await request.get('/api/auth/captcha')
    if (res.code === 200 && res.data) {
      captchaImg.value = res.data.imageBase64 || ''
      captchaKey.value = res.data.uuid || ''
      captchaCode.value = ''
    }
  } catch (e) {
    errorMsg.value = '验证码加载失败，点击图片重试'
  }
}

// 设备判断：窄屏或移动 UA → 手机端，否则电脑端
const isMobile = ref(false)
function detectDevice() {
  const narrow = window.matchMedia('(max-width: 768px)').matches
  const ua = /Android|iPhone|iPad|iPod|Mobile|Mobi/i.test(navigator.userAgent)
  isMobile.value = narrow || ua
}
function chooseDevice(type) {
  isMobile.value = type === 'mobile'
}

function userUrl() {
  return isMobile.value ? H5_URL : PC_URL
}

// 游客浏览：带 target 参数以便目标端识别为浏览（无需 token）
function goAdminLogin() {
  window.open('/admin/', '_blank')
}

function goBrowse() {
  const url = userUrl()
  window.open(url, '_blank')
}

// 登录后角色分流跳转（开发跨端口带 token；生产同域共享 localStorage）
function redirectWithToken(target, role) {
  if (!token) return
  // 同域：把 token 写入目标端专用 key，跳转后立刻具备登录态
  try {
    if (role === 'ADMIN' || role === 'SUPER_ADMIN') {
      localStorage.setItem('stray_animal_token_admin', token)
    }
    const isH5 = String(target).includes('h5') || (isMobile.value && !String(target).includes('admin'))
    const isPc = !String(target).includes('admin') && !isH5
    if (String(target).includes('admin') || role === 'ADMIN' || role === 'SUPER_ADMIN') {
      // already set admin
    } else if (isH5) {
      localStorage.setItem('stray_animal_token_h5', token)
    } else if (isPc) {
      localStorage.setItem('stray_animal_token_pc', token)
    }
  } catch (e) {}
  // URL 带 token 便于跨端口开发；同域也会被目标端 mountPortalToken 吸收
  const base = `${target}${String(target).includes('?') ? '&' : '?'}token=${encodeURIComponent(token)}${role ? `&role=${role}` : ''}`
  window.location.href = base
}

let token = ''
async function handleLogin() {
  errorMsg.value = ''
  if (!username.value || !password.value) {
    errorMsg.value = '请输入用户名和密码'
    return
  }
  if (!captchaCode.value) {
    errorMsg.value = '请输入图形验证码'
    return
  }
  loading.value = true
  try {
    const res = await request.post('/api/auth/login', {
      username: username.value,
      password: password.value,
      captchaKey: captchaKey.value,
      captchaCode: captchaCode.value
    })
    const data = res.data || {}
    token = data.token
    const role = data.user?.role || data.userInfo?.role
    setToken(token)

    // FE-6：角色不再写入 localStorage；admin 端权限判定已改为服务端用户信息（store.userInfo）
    if (role === 'ADMIN' || role === 'SUPER_ADMIN') {
      redirectWithToken(ADMIN_URL, role)
    } else {
      redirectWithToken(userUrl())
    }
  } catch (e) {
    errorMsg.value = e.message || '登录失败，请检查用户名或密码'
    loadCaptcha()
  } finally {
    loading.value = false
  }
}

function startCodeCooldown() {
  codeCooldown.value = 60
  if (cooldownTimer) clearInterval(cooldownTimer)
  cooldownTimer = setInterval(() => {
    codeCooldown.value -= 1
    if (codeCooldown.value <= 0) {
      codeCooldown.value = 0
      clearInterval(cooldownTimer)
      cooldownTimer = null
    }
  }, 1000)
}

async function sendEmailCode() {
  errorMsg.value = ''
  noticeMsg.value = ''
  if (!email.value) {
    errorMsg.value = '请输入邮箱'
    return
  }
  if (!captchaCode.value) {
    errorMsg.value = '请输入图形验证码'
    return
  }
  try {
    await request.post('/api/auth/send-code', {
      email: email.value,
      captchaKey: captchaKey.value,
      captchaCode: captchaCode.value
    })
    noticeMsg.value = '验证码已发送，请查收邮箱'
    startCodeCooldown()
  } catch (e) {
    errorMsg.value = e.message || '发送失败，请稍后重试'
  } finally {
    // 图形验证码一次性有效，无论成功失败都刷新
    loadCaptcha()
  }
}

async function handleRegister() {
  errorMsg.value = ''
  noticeMsg.value = ''
  if (!username.value || !password.value) {
    errorMsg.value = '请输入用户名和密码'
    return
  }
  if (username.value.length < 3 || username.value.length > 20) {
    errorMsg.value = '用户名长度需在 3-20 个字符之间'
    return
  }
  if (password.value.length < 6 || password.value.length > 20) {
    errorMsg.value = '密码长度需在 6-20 个字符之间'
    return
  }
  if (!email.value) {
    errorMsg.value = '请输入邮箱'
    return
  }
  if (!emailCode.value) {
    errorMsg.value = '请输入邮箱验证码'
    return
  }
  loading.value = true
  try {
    const res = await request.post('/api/auth/register', {
      username: username.value,
      password: password.value,
      email: email.value,
      code: emailCode.value
    })
    const data = res.data || {}
    if (!data.token) {
      errorMsg.value = '注册失败，请重试'
      return
    }
    token = data.token
    const role = data.user?.role || data.userInfo?.role || 'USER'
    setToken(token)
    if (role === 'ADMIN' || role === 'SUPER_ADMIN') {
      redirectWithToken(ADMIN_URL, role)
    } else {
      redirectWithToken(userUrl())
    }
  } catch (e) {
    errorMsg.value = e.message || '注册失败，请检查填写内容'
    loadCaptcha()
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  if (redirectIfAdmin()) return
  detectDevice()
  window.addEventListener('resize', detectDevice)
  loadCaptcha()
})

// FE-8：组件卸载时移除 resize 监听与倒计时
onBeforeUnmount(() => {
  window.removeEventListener('resize', detectDevice)
  if (cooldownTimer) {
    clearInterval(cooldownTimer)
    cooldownTimer = null
  }
})
</script>

<style scoped>
.portal {
  max-width: 560px;
  margin: 0 auto;
  padding: 24px 16px;
}
.portal-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 28px;
}
.logo {
  font-size: 20px;
  font-weight: 700;
  color: var(--fx-primary);
}
.device-tag {
  font-size: 12px;
  color: var(--fx-muted);
  background: var(--fx-card);
  border-radius: 12px;
  padding: 4px 10px;
}
.entry-cards {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
}
.entry-card {
  flex: 1;
  border: 2px solid var(--fx-line);
  border-radius: 14px;
  background: var(--fx-card);
  padding: 20px 12px;
  text-align: center;
  cursor: pointer;
  transition: all 0.2s;
}
.entry-card.active {
  border-color: var(--fx-primary);
  box-shadow: 0 6px 18px rgba(47, 107, 79, 0.18);
}
.entry-icon {
  font-size: 34px;
}
.entry-name {
  font-size: 16px;
  font-weight: 600;
  margin: 8px 0 4px;
  color: var(--fx-ink);
}
.entry-desc {
  font-size: 12px;
  color: var(--fx-muted);
}
.admin-entry { margin-left: 8px; }
.guest-actions {
  text-align: center;
  margin-bottom: 24px;
}
.ghost-btn {
  background: none;
  border: none;
  color: var(--fx-primary);
  cursor: pointer;
  font-size: 14px;
  text-decoration: underline;
}
.login-panel {
  background: var(--fx-card);
  border-radius: 16px;
  padding: 24px;
  box-shadow: 0 8px 28px rgba(46, 75, 61, 0.12);
}
.login-panel h2 {
  font-size: 16px;
  margin-bottom: 16px;
  text-align: center;
  color: var(--fx-ink);
}
.mode-tabs {
  display: flex;
  gap: 8px;
  margin-bottom: 12px;
}
.mode-tab {
  flex: 1;
  padding: 8px;
  border: 1px solid #d0d7de;
  border-radius: 6px;
  background: #fff;
  cursor: pointer;
}
.mode-tab.active {
  background: #2f6b4f;
  color: #fff;
  border-color: #2f6b4f;
}
.send-code {
  white-space: nowrap;
  padding: 0 10px;
  margin-left: 6px;
}
.login-form {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.field {
  width: 100%;
  padding: 12px;
  border: 1px solid var(--fx-line);
  border-radius: 10px;
  font-size: 15px;
  color: var(--fx-ink);
  background: #fff;
}
.field:focus {
  outline: none;
  border-color: var(--fx-primary);
  box-shadow: 0 0 0 3px rgba(47, 107, 79, 0.12);
}
.captcha-row {
  display: flex;
  gap: 10px;
  align-items: center;
}
.captcha-input {
  flex: 1;
}
.captcha-img {
  width: 110px;
  height: 44px;
  border-radius: 10px;
  cursor: pointer;
  border: 1px solid var(--fx-line);
  object-fit: cover;
  flex-shrink: 0;
}
.captcha-placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: var(--fx-muted);
  background: var(--fx-primary-soft);
}
.primary-btn {
  width: 100%;
  padding: 12px;
  background: linear-gradient(135deg, #2f6b4f 0%, #3a7d5e 100%);
  color: #fff;
  border: none;
  border-radius: 10px;
  font-size: 16px;
  cursor: pointer;
  transition: filter 0.2s;
}
.primary-btn:hover:not(:disabled) {
  filter: brightness(1.06);
}
.primary-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
.error {
  color: #c4553d;
  font-size: 13px;
  margin-top: 10px;
  text-align: center;
}
.tip {
  color: var(--fx-muted);
  font-size: 12px;
  margin-top: 12px;
  text-align: center;
}
.portal-footer {
  text-align: center;
  color: var(--fx-muted);
  font-size: 12px;
  margin-top: 28px;
}
@media (max-width: 768px) {
  .entry-card {
    padding: 16px 8px;
  }
  .login-panel {
    padding: 20px;
  }
}
</style>