import http from './http'
import { mockLogin, mockRegister } from './mock'

/**
 * W1 默认使用浏览器内 Mock，便于后端尚未合入时先走查界面；
 * 真实联调时在 .env.local 设置 VITE_USE_MOCK=false。
 */
export const USING_MOCK = String(import.meta.env.VITE_USE_MOCK ?? 'true').toLowerCase() !== 'false'

/**
 * (1) 注册：公开仅允许 STUDENT（CN-030）
 */
export function registerApi(payload) {
  const body = {
    username: payload.username,
    password: payload.password,
    role: 'STUDENT'
  }
  return USING_MOCK ? mockRegister(body) : http.post('/auth/register', body)
}

/**
 * (2) 登录：返回 { token, role, expiresIn }
 */
export function loginApi(payload) {
  const body = {
    username: payload.username,
    password: payload.password
  }
  return USING_MOCK ? mockLogin(body) : http.post('/auth/login', body)
}
