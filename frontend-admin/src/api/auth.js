import request from './request'

/**
 * 管理员登录
 */
export function loginApi(data) {
  return request.post('/api/auth/login', data)
}

/**
 * 获取当前管理员信息
 */
export function getAdminProfileApi() {
  return request.get('/api/admin/profile')
}

/**
 * 修改密码
 */
export function changePasswordApi(data) {
  return request.put('/api/admin/password', data)
}
