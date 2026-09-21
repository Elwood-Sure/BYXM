import request from './request'

/**
 * 获取操作日志
 */
export function getLogListApi(params) {
  return request.get('/api/admin/logs', { params })
}

/**
 * 获取日志详情
 */
export function getLogDetailApi(id) {
  return request.get(`/api/admin/logs/${id}`)
}

/**
 * 导出操作日志
 */
export function exportOperationLogsApi(params) {
  return request.get('/api/admin/logs/export', {
    params,
    responseType: 'blob'
  })
}
