import request from './request'

/**
 * 获取消息列表
 */
export function getMessageListApi(params) {
  return request.get('/api/messages', { params })
}

/**
 * 获取未读消息数量
 */
export function getUnreadCountApi() {
  return request.get('/api/messages/unread-count')
}

/**
 * 获取消息详情
 */
export function getMessageDetailApi(id) {
  return request.get(`/api/messages/${id}`)
}

/**
 * 标记消息已读
 */
export function markReadApi(id) {
  return request.patch(`/api/messages/${id}/read`)
}

/**
 * 全部标记已读
 */
export function markAllReadApi() {
  return request.patch('/api/messages/read-all')
}

/**
 * 删除消息
 */
export function deleteMessageApi(id) {
  return request.delete(`/api/messages/${id}`)
}
