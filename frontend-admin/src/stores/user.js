import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { loginApi } from '@/api/admin'
import { getUserProfileApi } from '@/api/user'
import { setToken, removeToken, getToken } from '@/utils/auth'

export const useUserStore = defineStore('user', () => {
  const token = ref(getToken() || '')
  const userInfo = ref(null)

  const isLoggedIn = computed(() => !!token.value)
  // 角色以服务端返回的用户信息为单一数据源（FE-6），不再读取可篡改的 localStorage
  const role = computed(() => userInfo.value?.role || '')
  const isAdmin = computed(() => role.value === 'ADMIN' || role.value === 'SUPER_ADMIN')

  async function login(loginData) {
    const res = await loginApi(loginData)
    if (res.code === 200) {
      token.value = res.data.token
      setToken(res.data.token)
      userInfo.value = res.data.userInfo || res.data.user || null

      // 校验管理员角色（以后端返回为准）
      if (!isAdmin.value) {
        logout()
        throw new Error('无管理员权限')
      }
    }
    return res
  }

  /**
   * 从服务端拉取当前用户信息（刷新页面后恢复角色判定用）。
   */
  async function fetchUserInfo() {
    if (userInfo.value) {
      return userInfo.value
    }
    const res = await getUserProfileApi()
    if (res.code === 200) {
      userInfo.value = res.data
      return res.data
    }
    return null
  }

  function logout() {
    token.value = ''
    userInfo.value = null
    removeToken()
  }

  return {
    token,
    userInfo,
    role,
    isLoggedIn,
    isAdmin,
    login,
    fetchUserInfo,
    logout
  }
})