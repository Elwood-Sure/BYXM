import request from './request'

/**
 * 提交领养申请
 */
export function submitAdoptionApply(data) {
  return request.post('/api/adoption/apply', data)
}

/**
 * 获取我的领养申请列表
 */
export function getMyAdoptions(params) {
  return request.get('/api/adoption/my', { params })
}

/**
 * 获取领养申请详情
 */
export function getAdoptionDetail(id) {
  return request.get(`/api/adoption/${id}`)
}

/**
 * 检查是否已申请某只动物
 */
export function checkApplied(animalId) {
  return request.get('/api/adoption/my', { params: { page: 1, size: 100, animalId } })
}

/**
 * 撤回领养申请
 */
export function cancelAdoption(id) {
  return request.post(`/api/adoption/${id}/cancel`)
}


export function userSignAgreementApi(id, data) {
  return request.post(`/api/adoption/${id}/sign`, data || {})
}

export function submitFollowUpApi(id, data) {
  return request.post(`/api/adoption/${id}/follow-up`, data)
}
