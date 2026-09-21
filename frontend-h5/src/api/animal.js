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

/**
 * 获取动物地图点位数据（带坐标记录，用于地图视图渲染）
 * 复用分页接口 + 大 size，仅取有坐标的记录
 */
export function getAnimalMapApi(params) {
  return request.get('/api/animals', { params: { ...params, size: 999 } })
}