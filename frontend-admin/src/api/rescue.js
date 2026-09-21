import request from './request'

/**
 * 获取救助信息列表
 */
export function getRescueListApi(params) {
  return request.get('/api/admin/rescues', { params })
}

/**
 * 获取救助详情
 */
export function getRescueDetailApi(id) {
  return request.get(`/api/admin/rescues/${id}`)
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
 * 标记无法处理
 */
export function unableRescueApi(id, data) {
  return request.put(`/api/admin/rescues/${id}/unable`, data)
}

/**
 * 批量结案救助
 */
export function batchResolveRescuesApi(ids, status, followNotes) {
  return request.post('/api/admin/rescues/batch/resolve', { ids, status, followNotes })
}

/**
 * 导出救助列表
 */
export function exportRescuesApi(params) {
  return request.get('/api/admin/rescues/export', {
    params,
    responseType: 'blob'
  })
}
