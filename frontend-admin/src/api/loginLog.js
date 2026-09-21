import request from './request'

/**
 * 获取登录日志列表
 */
export function getLoginLogListApi(params) {
  return request.get('/api/admin/login-logs', { params })
}

/**
 * 导出登录日志
 */
export function exportLoginLogsApi(params) {
  return request.get('/api/admin/login-logs/export', {
    params,
    responseType: 'blob'
  })
}
