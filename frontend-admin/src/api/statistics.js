import request from './request'

/**
 * 获取数据统计
 */
export function getStatisticsApi() {
  return request.get('/api/admin/statistics')
}

/**
 * 获取看板统计概览
 */
export function getDashboardStatsApi() {
  return request.get('/api/admin/dashboard/stats')
}

/**
 * 获取动物数量趋势数据
 */
export function getAnimalTrendApi(params) {
  return request.get('/api/admin/statistics/animal-trend', { params })
}

/**
 * 获取领养率统计
 */
export function getAdoptionRateApi() {
  return request.get('/api/admin/statistics/adoption-rate')
}

/**
 * 获取用户增长数据
 */
export function getUserGrowthApi(params) {
  return request.get('/api/admin/statistics/user-growth', { params })
}
