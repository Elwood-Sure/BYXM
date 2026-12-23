import request from './request'

/**
 * 获取配置列表
 */
export function getConfigListApi() {
  return request.get('/api/admin/config/list')
}

/**
 * 更新单个配置
 */
export function updateConfigApi(key, value) {
  return request.put(`/api/admin/config/${key}`, { value })
}

/**
 * 批量更新配置
 */
export function batchUpdateConfigApi(configs) {
  return request.post('/api/admin/config/batch', { configs })
}
