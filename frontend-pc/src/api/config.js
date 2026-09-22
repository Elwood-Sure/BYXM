import request from './request'

/**
 * 获取所有公开配置（返回 Map）
 */
export function getAllConfigApi() {
  return request.get('/api/config/all')
}

/**
 * 获取协议内容
 * @param {string} type - 协议类型：user/privacy
 */
export function getAgreementApi(type) {
  return request.get(`/api/config/agreement/${type}`)
}
