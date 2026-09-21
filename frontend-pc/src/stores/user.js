import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { loginApi } from '@/api/auth'
import { getUserInfoApi, updateUserApi } from '@/api/user'
import { setToken, removeToken, getToken } from '@/utils/auth'

export const useUserStore = defineStore('user', () => {
  // state
  const token = ref(getToken() || '')
  const userInfo = ref(null)

  // getters
  const isLoggedIn = computed(() => !!token.value)

  // actions
  async function login(loginData) {
    const res = await loginApi(loginData)
    if (res.code === 200) {
      token.value = res.data.token
      setToken(res.data.token)
      userInfo.value = res.data.userInfo || null
    }
    return res
  }

  async function fetchUserInfo() {
    try {
      const res = await getUserInfoApi()
      if (res.code === 200) {
        userInfo.value = res.data
      }
    } catch (error) {
      console.error('获取用户信息失败:', error)
    }
  }

  async function updateUser(data) {
    const res = await updateUserApi(data)
    if (res.code === 200 && userInfo.value) {
      Object.assign(userInfo.value, data)
    }
    return res
  }

  function logout() {
    token.value = ''
    userInfo.value = null
    removeToken()
  }

  return {
    token,
    userInfo,
    isLoggedIn,
    login,
    logout,
    fetchUserInfo,
    updateUser
  }
})