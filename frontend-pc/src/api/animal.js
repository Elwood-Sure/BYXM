import request from './request'

/**
 * 获取动物列表（公开）
 */
export function getAnimalListApi(params) {
  return request.get('/api/animals', { params })
}

/**
 * 获取动物详情（公开）
 */
export function getAnimalDetailApi(id) {
  return request.get(`/api/animals/${id}`)
}