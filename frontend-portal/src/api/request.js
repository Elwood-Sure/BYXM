import axios from 'axios'
import { getToken } from '@/utils/auth'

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
  (error) => Promise.reject(error)
)

// 响应拦截器
request.interceptors.response.use(
  (response) => {
    const data = response.data
    if (data.code !== 200 && data.code !== undefined) {
      return Promise.reject(new Error(data.message || '请求失败'))
    }
    return data
  },
  (error) => {
    if (error.response) {
      const { status } = error.response
      if (status === 401) {
        return Promise.reject(new Error('登录已过期，请重新登录'))
      } else if (status === 403) {
        return Promise.reject(new Error('没有权限访问'))
      } else if (status === 500) {
        return Promise.reject(new Error('服务器错误，请稍后重试'))
      }
    }
    return Promise.reject(new Error('网络异常，请检查网络连接'))
  }
)

export default request