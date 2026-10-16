const TOKEN_KEY = 'stray_animal_token_admin'

export function getToken() {
  return localStorage.getItem(TOKEN_KEY)
}

export function setToken(token) {
  localStorage.setItem(TOKEN_KEY, token)
}

export function removeToken() {
  localStorage.removeItem(TOKEN_KEY)
  // 清理旧版角色缓存，角色统一以服务端用户信息（store.userInfo）为单一数据源
  localStorage.removeItem('stray_animal_admin_role')
}