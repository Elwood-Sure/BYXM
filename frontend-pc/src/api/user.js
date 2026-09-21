import request from './request'

/**
 * 用户注册
 */
export function registerApi(data) {
  return request.post('/api/auth/register', data)
}

/**
 * 用户登录
 */
export function loginApi(data) {
  return request.post('/api/auth/login', data)
}

/**
 * 获取当前用户信息
 */
export function getUserInfoApi() {
  return request.get('/api/user/profile')
}

/**
 * 更新用户信息
 */
export function updateUserApi(data) {
  return request.put('/api/user/profile', data)
}

/**
 * 修改密码
 */
export function updatePasswordApi(data) {
  return request.put('/api/user/password', data)
}