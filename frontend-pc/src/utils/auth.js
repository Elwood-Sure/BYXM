const TOKEN_KEY = 'stray_animal_token_pc'

export function getToken() {
  return localStorage.getItem(TOKEN_KEY)
}

export function setToken(token) {
  localStorage.setItem(TOKEN_KEY, token)
}

export function removeToken() {
  localStorage.removeItem(TOKEN_KEY)
}

/**
 * 同域下从门户会话恢复登录态（解决门户登录后直接打开本站仍未登录）
 */
export function syncFromPortal() {
  if (localStorage.getItem(TOKEN_KEY)) return
  const portal = localStorage.getItem('stray_animal_token_portal')
  if (portal) {
    localStorage.setItem(TOKEN_KEY, portal)
  }
}

export function getIsLoggedIn() {
  return !!getToken()
}
