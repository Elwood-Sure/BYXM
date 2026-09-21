/**
 * 日期格式化工具
 */

/**
 * 格式化为 YYYY-MM-DD
 */
export function formatDate(time) {
  if (!time) return ''
  return String(time).slice(0, 10)
}

/**
 * 格式化为 YYYY-MM-DD HH:mm
 */
export function formatDateTime(time) {
  if (!time) return ''
  return String(time).slice(0, 16)
}