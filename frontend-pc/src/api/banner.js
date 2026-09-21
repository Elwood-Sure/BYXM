import request from './request'

/**
 * 获取轮播图列表（公开）
 * @param {string} position - 位置：home(PC端) / h5(移动端)
 */
export function getBannerListApi(position) {
  return request.get('/api/banners', { params: { position } })
}
