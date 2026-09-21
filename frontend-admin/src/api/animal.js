import request from './request'

/**
 * 获取动物管理列表
 */
export function getAnimalListApi(params) {
  return request.get('/api/admin/animals', { params })
}

/**
 * 获取动物详情
 */
export function getAnimalDetailApi(id) {
  return request.get(`/api/admin/animals/${id}`)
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
 * 更新动物状态
 */
export function updateAnimalStatusApi(id, status) {
  return request.patch(`/api/admin/animals/${id}/status`, { status })
}

/**
 * 批量删除动物
 */
export function batchRemoveAnimalsApi(ids) {
  return request.post('/api/admin/animals/batch/remove', { ids })
}

/**
 * 批量更新动物状态
 */
export function batchUpdateAnimalStatusApi(ids, status) {
  return request.post('/api/admin/animals/batch/status', { ids, status })
}

/**
 * 导出动物列表
 */
export function exportAnimalsApi(params) {
  return request.get('/api/admin/animals/export', {
    params,
    responseType: 'blob'
  })
}
