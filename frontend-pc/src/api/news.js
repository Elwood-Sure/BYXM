import request from './request'

/**
 * 获取资讯列表（公开）
 */
export function getNewsListApi(params) {
  return request.get('/api/public/news', { params })
}

/**
 * 获取资讯详情（公开）
 */
export function getNewsDetailApi(id) {
  return request.get(`/api/public/news/${id}`)
}