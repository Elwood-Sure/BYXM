import axios from 'axios'
import { getToken, removeToken } from '@/utils/auth'
import { showToast } from 'vant'

const request = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '',
  timeout: 15000
})

// 请求拦截器
request.interceptors.request.use(
  (config) => {
    const token = getToken()
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => {
    return Promise.reject(error)
  }
)

// 响应拦截器
request.interceptors.response.use(
  (response) => {
    const data = response.data
    // 文件下载等特殊场景直接返回
    if (response.config.responseType === 'blob') {
      return response
    }
    // 业务错误
    if (data.code !== 200 && data.code !== undefined) {
      showToast(data.message || '请求失败')
      return Promise.reject(new Error(data.message || '请求失败'))
    }
    return data
  },
  (error) => {
    if (error.response) {
      const { status } = error.response
      if (status === 401) {
        removeToken()
        showToast('登录已过期，请重新登录')
        window.location.href = (import.meta.env.BASE_URL || '/') + 'login'
      } else if (status === 403) {
        if (!getToken()) {
          return Promise.reject(error)
        }
        showToast('没有权限访问')
      } else if (status === 500) {
        showToast('服务器错误，请稍后重试')
      } else {
        showToast('网络错误，请检查网络连接')
      }
    } else {
      showToast('网络异常，请检查网络连接')
    }
    return Promise.reject(error)
  }
)

export default request