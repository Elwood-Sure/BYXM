import request from './request'

/**
 * 获取消息列表
 * @param {Object} params - page, size, type, isRead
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
 * @param {Number|String} id
 */
export function getMessageDetailApi(id) {
  return request.get(`/api/messages/${id}`)
}

/**
 * 标记消息为已读
 * @param {Number|String} id
 */
export function markReadApi(id) {
  return request.patch(`/api/messages/${id}/read`)
}

/**
 * 标记全部消息为已读
 */
export function markAllReadApi() {
  return request.patch('/api/messages/read-all')
}

/**
 * 删除消息
 * @param {Number|String} id
 */
export function deleteMessageApi(id) {
  return request.delete(`/api/messages/${id}`)
}
