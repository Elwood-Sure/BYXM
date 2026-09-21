import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { loginApi } from '@/api/admin'
import { setToken, removeToken, getToken, setRole, removeRole, getRole } from '@/utils/auth'

export const useUserStore = defineStore('user', () => {
  const token = ref(getToken() || '')
  const role = ref(getRole() || '')
  const userInfo = ref(null)

  const isLoggedIn = computed(() => !!token.value)
  const isAdmin = computed(() => role.value === 'ADMIN' || role.value === 'SUPER_ADMIN')

  async function login(loginData) {
    const res = await loginApi(loginData)
    if (res.code === 200) {
      token.value = res.data.token
      setToken(res.data.token)
      userInfo.value = res.data.userInfo || null
      role.value = res.data.userInfo?.role || ''
      setRole(role.value)

      // 校验管理员角色
      if (role.value !== 'ADMIN' && role.value !== 'SUPER_ADMIN') {
        logout()
        throw new Error('无管理员权限')
      }
    }
    return res
  }

  function logout() {
    token.value = ''
    role.value = ''
    userInfo.value = null
    removeToken()
    removeRole()
  }

  return {
    token,
    role,
    userInfo,
    isLoggedIn,
    isAdmin,
    login,
    logout
  }
})