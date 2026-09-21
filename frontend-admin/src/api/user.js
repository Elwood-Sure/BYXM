import request from './request'

/**
 * 获取用户列表
 */
export function getUserListApi(params) {
  return request.get('/api/admin/users', { params })
}

/**
 * 获取用户详情
 */
export function getUserDetailApi(id) {
  return request.get(`/api/admin/users/${id}`)
}

/**
 * 更新用户状态
 */
export function updateUserStatusApi(id, status) {
  return request.patch(`/api/admin/users/${id}/status`, { status })
}

/**
 * 删除用户
 */
export function deleteUserApi(id) {
  return request.delete(`/api/admin/users/${id}`)
}

/**
 * 新增管理员
 */
export function addAdminApi(data) {
  return request.post('/api/admin/users/admin', data)
}

/**
 * 重置用户密码
 */
export function resetPasswordApi(id, newPassword) {
  return request.put(`/api/admin/users/${id}/reset-password`, { newPassword })
}

/**
 * 获取当前用户资料
 */
export function getUserProfileApi() {
  return request.get('/api/user/profile')
}

/**
 * 更新当前用户资料
 */
export function updateUserProfileApi(data) {
  return request.put('/api/user/profile', data)
}

/**
 * 修改当前用户密码
 */
export function updateUserPasswordApi(data) {
  return request.put('/api/user/password', data)
}

/**
 * 批量更新用户状态
 */
export function batchUpdateUserStatusApi(ids, status) {
  return request.post('/api/admin/users/batch/status', { ids, status })
}

/**
 * 批量删除用户
 */
export function batchRemoveUsersApi(ids) {
  return request.post('/api/admin/users/batch/remove', { ids })
}

/**
 * 导出用户列表
 */
export function exportUsersApi(params) {
  return request.get('/api/admin/users/export', {
    params,
    responseType: 'blob'
  })
}
