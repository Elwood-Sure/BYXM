// 门户跳入：读取 URL 携带的 ?token= 与 ?role=（管理员）落地本地存储
// 开发环境跨端口跳转时由门户传入；生产同域下 localStorage 已共享，本逻辑幂等无害。
import { setToken, setRole } from '@/utils/auth'

export function mountPortalToken() {
  const params = new URLSearchParams(window.location.search)
  const token = params.get('token')
  const role = params.get('role')
  if (token) {
    setToken(token)
    if (role === 'ADMIN' || role === 'SUPER_ADMIN') {
      setRole(role)
    }
    // 清除 URL 中的 token/role，避免刷新后残留
    params.delete('token')
    params.delete('role')
    const newSearch = params.toString()
    const newUrl = window.location.pathname + (newSearch ? `?${newSearch}` : '') + window.location.hash
    window.history.replaceState({}, '', newUrl)
  }
}