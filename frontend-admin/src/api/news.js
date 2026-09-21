import request from './request'

/**
 * 获取资讯列表
 */
export function getNewsListApi(params) {
  return request.get('/api/admin/news', { params })
}

/**
 * 获取资讯详情
 */
export function getNewsDetailApi(id) {
  return request.get(`/api/admin/news/${id}`)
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

/**
 * 批量删除资讯
 */
export function batchRemoveNewsApi(ids) {
  return request.post('/api/admin/news/batch/remove', { ids })
}

/**
 * 批量更新资讯状态
 */
export function batchUpdateNewsStatusApi(ids, status) {
  return request.post('/api/admin/news/batch/status', { ids, status })
}

/**
 * 导出资讯列表
 */
export function exportNewsApi(params) {
  return request.get('/api/admin/news/export', {
    params,
    responseType: 'blob'
  })
}
