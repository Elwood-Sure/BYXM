import request from './request'

/**
 * 获取领养申请列表
 */
export function getAdoptionListApi(params) {
  return request.get('/api/admin/adoptions', { params })
}

/**
 * 获取领养申请详情
 */
export function getAdoptionDetailApi(id) {
  return request.get(`/api/admin/adoptions/${id}`)
}

/**
 * 审核领养申请
 */
export function reviewAdoptionApi(id, data) {
  return request.post(`/api/admin/adoptions/${id}/review`, data)
}

/**
 * 签署领养协议
 */
export function signAdoptionApi(id) {
  return request.post(`/api/admin/adoptions/${id}/sign`)
}

/**
 * 批量审核领养申请
 */
export function batchReviewAdoptionsApi(ids, status, comment) {
  return request.post('/api/admin/adoptions/batch/review', { ids, status, comment })
}

/**
 * 导出领养申请列表
 */
export function exportAdoptionsApi(params) {
  return request.get('/api/admin/adoptions/export', {
    params,
    responseType: 'blob'
  })
}


export function scheduleVisitApi(id, data) {
  return request.post(`/api/admin/adoptions/${id}/visit`, data)
}

export function visitResultApi(id, data) {
  return request.post(`/api/admin/adoptions/${id}/visit-result`, data)
}

export function pickupAdoptionApi(id) {
  return request.post(`/api/admin/adoptions/${id}/pickup`)
}

export function completeAdoptionApi(id, data) {
  return request.post(`/api/admin/adoptions/${id}/complete`, data)
}
