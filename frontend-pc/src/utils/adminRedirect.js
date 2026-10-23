/**
 * 身份定向：已登录管理员重新从普通入口进入时，直接进管理后台
 */
export function redirectIfAdmin() {
  if (typeof window === 'undefined') return false
  const path = window.location.pathname || ''
  if (path.startsWith('/admin')) return false
  const adminToken = localStorage.getItem('stray_animal_token_admin')
  if (!adminToken) return false
  const base = path.startsWith('/h5') || path.startsWith('/portal') ? path.split('/')[1] : ''
  const adminUrl = path.startsWith('/h5') || path.startsWith('/portal')
    ? '/admin/'
    : '/admin/'
  window.location.replace(adminUrl)
  return true
}
