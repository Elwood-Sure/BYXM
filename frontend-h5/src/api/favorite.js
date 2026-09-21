import request from './request'

/**
 * 添加收藏
 */
export function addFavorite(animalId) {
  return request.post('/api/favorites', { animalId })
}

/**
 * 取消收藏
 */
export function removeFavorite(animalId) {
  return request.delete(`/api/favorites/${animalId}`)
}

/**
 * 获取我的收藏列表
 */
export function getMyFavorites(params) {
  return request.get('/api/favorites', { params })
}

/**
 * 检查单只动物的收藏状态
 */
export function checkFavoriteStatus(animalId) {
  return request.get(`/api/favorites/status/${animalId}`)
}
