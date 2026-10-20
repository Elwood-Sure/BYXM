import request from './request'

/**
 * 获取图形验证码
 */
export function getCaptchaApi() {
  return request.get('/api/auth/captcha')
}

/**
 * 发送邮箱验证码
 */
export function sendCodeApi(email) {
  return request.post('/api/auth/send-code', { email })
}

/**
 * 忘记密码重置密码
 */
export function forgetPasswordApi(data) {
  return request.post('/api/auth/forget-password', data)
}

/**
 * 用户登录
 */
export function loginApi(data) {
  return request.post('/api/auth/login', data)
}

/**
 * 用户注册
 */
export function registerApi(data) {
  return request.post('/api/auth/register', data)
}
