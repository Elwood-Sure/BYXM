// 门户跳入：读取 URL 携带的 ?token= 落地本地存储
// 角色不再写入 localStorage，统一以服务端用户信息（store.userInfo）为单一数据源（FE-6）。
import { setToken } from '@/utils/auth'

export function mountPortalToken() {
  // 仅开发环境接受 URL token，避免生产会话注入
  if (!import.meta.env.DEV) return
  const params = new URLSearchParams(window.location.search)
  const token = params.get('token')
  if (token) {
    setToken(token)
    // 清除 URL 中的 token，避免刷新后残留
    params.delete('token')
    params.delete('role')
    const newSearch = params.toString()
    const newUrl = window.location.pathname + (newSearch ? `?${newSearch}` : '') + window.location.hash
    window.history.replaceState({}, '', newUrl)
  }
}