import request from './request'

/**
 * 获取轮播图列表
 */
export function getBannerListApi(params) {
  return request.get('/api/admin/banners', { params })
}

/**
 * 获取轮播图详情
 */
export function getBannerDetailApi(id) {
  return request.get(`/api/admin/banners/${id}`)
}

/**
 * 新增轮播图
 */
export function addBannerApi(data) {
  return request.post('/api/admin/banners', data)
}

/**
 * 编辑轮播图
 */
export function updateBannerApi(id, data) {
  return request.put(`/api/admin/banners/${id}`, data)
}

/**
 * 更新轮播图状态
 */
export function updateBannerStatusApi(id, status) {
  return request.patch(`/api/admin/banners/${id}/status`, { status })
}

/**
 * 删除轮播图
 */
export function deleteBannerApi(id) {
  return request.delete(`/api/admin/banners/${id}`)
}
