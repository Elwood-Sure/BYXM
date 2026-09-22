import request from './request'

/**
 * 管理员登录
 */
export function loginApi(data) {
  return request.post('/api/auth/login', data)
}

/**
 * 获取图形验证码（SEC-2 强制校验）
 */
export function getCaptchaApi() {
  return request.get('/api/auth/captcha')
}

/**
 * 获取动物管理列表
 */
export function getAnimalManageListApi(params) {
  return request.get('/api/admin/animals', { params })
}

/**
 * 新增动物
 */
export function addAnimalApi(data) {
  return request.post('/api/admin/animals', data)
}

/**
 * 编辑动物
 */
export function updateAnimalApi(id, data) {
  return request.put(`/api/admin/animals/${id}`, data)
}

/**
 * 删除动物
 */
export function deleteAnimalApi(id) {
  return request.delete(`/api/admin/animals/${id}`)
}

/**
 * 获取领养申请列表
 */
export function getAdoptionListApi(params) {
  return request.get('/api/admin/adoptions', { params })
}

/**
 * 审核领养申请
 */
export function reviewAdoptionApi(id, data) {
  return request.post(`/api/admin/adoptions/${id}/review`, data)
}

/**
 * 获取救助信息列表
 */
export function getRescueListApi(params) {
  return request.get('/api/admin/rescues', { params })
}

/**
 * 接单处理救助
 */
export function handleRescueApi(id) {
  return request.put(`/api/admin/rescues/${id}/handle`)
}

/**
 * 解决/结案救助
 */
export function resolveRescueApi(id, data) {
  return request.put(`/api/admin/rescues/${id}/resolve`, data)
}

/**
 * 获取用户列表
 */
export function getUserListApi(params) {
  return request.get('/api/admin/users', { params })
}

/**
 * 更新用户状态
 */
export function updateUserStatusApi(id, status) {
  return request.patch(`/api/admin/users/${id}/status`, { status })
}

/**
 * 获取操作日志
 */
export function getLogListApi(params) {
  return request.get('/api/admin/logs', { params })
}

/**
 * 获取数据统计
 */
export function getStatisticsApi() {
  return request.get('/api/admin/statistics')
}

/**
 * 获取看板统计概览
 */
export function getDashboardStatsApi() {
  return request.get('/api/admin/dashboard/stats')
}

/**
 * 获取资讯列表
 */
export function getNewsListApi(params) {
  return request.get('/api/admin/news', { params })
}

/**
 * 新增资讯
 */
export function addNewsApi(data) {
  return request.post('/api/admin/news', data)
}

/**
 * 编辑资讯
 */
export function updateNewsApi(id, data) {
  return request.put(`/api/admin/news/${id}`, data)
}

/**
 * 上架/下架资讯
 */
export function updateNewsStatusApi(id, status) {
  return request.patch(`/api/admin/news/${id}/status`, { status })
}

/**
 * 删除资讯（逻辑删除）
 */
export function deleteNewsApi(id) {
  return request.delete(`/api/admin/news/${id}`)
}