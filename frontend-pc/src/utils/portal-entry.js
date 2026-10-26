// 门户跳入：读取 URL 携带的 ?token= 落地本地存储
// 开发环境跨端口跳转时由门户传入；生产同域下 localStorage 已共享，本逻辑幂等无害。
import { setToken, syncFromPortal } from '@/utils/auth'

export function mountPortalToken() {
  // 同域：无本端 token 时从门户会话恢复
  syncFromPortal()

  // 门户同域跳转：接受 URL token 落地本端会话
  const params = new URLSearchParams(window.location.search)
  const token = params.get('token')
  if (token) {
    setToken(token)
    // 清除 URL 中的 token，避免刷新后残留
    params.delete('token')
    const newSearch = params.toString()
    const newUrl = window.location.pathname + (newSearch ? `?${newSearch}` : '') + window.location.hash
    window.history.replaceState({}, '', newUrl)
  }
}