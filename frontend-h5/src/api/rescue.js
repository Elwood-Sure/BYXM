import request from './request'

/**
 * 提交救助上报
 */
export function submitRescueReport(data) {
  return request.post('/api/rescue/report', data)
}

/**
 * 获取我的救助记录列表
 */
export function getMyRescues(params) {
  return request.get('/api/rescue/my', { params })
}

/**
 * 获取救助详情
 */
export function getRescueDetail(id) {
  return request.get(`/api/rescue/${id}`)
}
