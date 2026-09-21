import request from './request'

/**
 * 获取所有公开配置（返回 Map）
 */
export function getAllConfigApi() {
  return request.get('/api/config/all')
}
